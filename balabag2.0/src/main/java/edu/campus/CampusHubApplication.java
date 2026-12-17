package edu.campus;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.*;

@SpringBootApplication @EnableMethodSecurity
public class CampusHubApplication {
    public static void main(String[] args) { SpringApplication.run(CampusHubApplication.class, args); }
    static String studentId(String surname, String section) { return "STU-" + idPart(surname, 12) + "-" + idPart(section, 12); }
    private static String idPart(String value, int max) { String part = value.toUpperCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", "-").replaceAll("(^-|-$)", ""); return part.substring(0, Math.min(part.length(), max)).replaceAll("-+$", ""); }
    static String studentId(String base, int number) { String suffix = "-" + number; return base.substring(0, Math.min(base.length(), 30 - suffix.length())).replaceAll("-+$", "") + suffix; }
    @Bean PasswordEncoder passwordEncoder() { return PasswordEncoderFactories.createDelegatingPasswordEncoder(); }
    @Bean UserDetailsService users(JdbcTemplate db) {
        return username -> {
            String actual = username;
            var rows = db.queryForList("SELECT status FROM accounts WHERE username=?", actual);
            if (rows.isEmpty()) {
                var students = db.queryForList("SELECT a.username,a.surname,a.course_section FROM accounts a JOIN account_roles r ON a.username=r.username WHERE r.role='STUDENT' ORDER BY a.created_at,a.username");
                var counts = new HashMap<String,Integer>();
                for (var student : students) {
                    String base = studentId((String) student.get("surname"), (String) student.get("course_section"));
                    int number = counts.merge(base, 1, Integer::sum);
                    if ((number == 1 ? base : studentId(base, number)).equalsIgnoreCase(username)) { actual = (String) student.get("username"); break; }
                }
                rows = db.queryForList("SELECT status FROM accounts WHERE username=?", actual);
            }
            if (rows.isEmpty()) throw new UsernameNotFoundException(username);
            var roles = db.queryForList("SELECT role FROM account_roles WHERE username=? ORDER BY role", String.class, actual);
            String password = db.queryForObject("SELECT password_hash FROM accounts WHERE username=?", String.class, actual);
            return User.withUsername(actual).password(password).roles(roles.toArray(String[]::new))
                    .disabled(!"ACTIVE".equals(rows.get(0).get("status"))).build();
        };
    }
    @Bean @Profile("!prod") CommandLineRunner demoUsers(JdbcTemplate db, PasswordEncoder encoder) {
        return args -> Map.of("student", "STUDENT", "faculty", "FACULTY", "staff", "STAFF", "admin", "ADMIN").forEach((name, role) -> {
            if (db.queryForObject("SELECT COUNT(*) FROM accounts WHERE username=?", Integer.class, name) == 0) {
                db.update("INSERT INTO accounts(username,password_hash,full_name,email,surname,course_section,status) VALUES(?,?,?,?,?,?, 'ACTIVE')", name, encoder.encode("campus123"), name, name + "@campus.local", name, "N/A");
                db.update("INSERT INTO account_roles(username,role) VALUES(?,?)", name, role);
            }
            db.update("UPDATE accounts SET surname=full_name,course_section='N/A' WHERE username=? AND surname=''", name);
        });
    }
    @Bean @Profile("prod") CommandLineRunner productionAdmin(JdbcTemplate db, PasswordEncoder encoder,
            @Value("${CAMPUS_ADMIN_ID:}") String adminId, @Value("${CAMPUS_ADMIN_PASSWORD:}") String password) {
        return args -> {
            if (adminId.isBlank() && password.isBlank()) return;
            if (!adminId.matches("[A-Za-z0-9._-]{1,30}") || password.length() < 12) throw new IllegalStateException("Set a 1-30 character CAMPUS_ADMIN_ID and a CAMPUS_ADMIN_PASSWORD of at least 12 characters");
            int exists = db.queryForObject("SELECT COUNT(*) FROM accounts WHERE username=?", Integer.class, adminId);
            if (exists == 0) {
                db.update("INSERT INTO accounts(username,password_hash,full_name,email,surname,course_section,status) VALUES(?,?,?,?,?,?, 'ACTIVE')", adminId, encoder.encode(password), adminId, "", adminId, "N/A");
                db.update("INSERT INTO account_roles(username,role) VALUES(?,'ADMIN')", adminId);
            } else if (db.queryForObject("SELECT COUNT(*) FROM account_roles WHERE username=? AND role='ADMIN'", Integer.class, adminId) == 0) {
                throw new IllegalStateException("CAMPUS_ADMIN_ID already belongs to a non-admin account; choose another admin ID");
            }
        };
    }
    @Bean SecurityFilterChain security(HttpSecurity http) throws Exception {
        return http.csrf(c -> c.disable()).authorizeHttpRequests(a -> a.requestMatchers("/", "/index.html", "/error", "/api/signup").permitAll().anyRequest().authenticated())
                .formLogin(f -> f.loginPage("/").loginProcessingUrl("/login").defaultSuccessUrl("/", true).permitAll())
                .logout(l -> l.logoutUrl("/logout").logoutSuccessUrl("/")).build();
    }
}

@RestController @RequestMapping("/api")
class CampusApi {
    private final JdbcTemplate db;
    private final PasswordEncoder encoder;
    CampusApi(JdbcTemplate db, PasswordEncoder encoder) { this.db = db; this.encoder = encoder; }

    @GetMapping("/me") Map<String, Object> me(Authentication u) {
        var row = rows("SELECT surname,course_section FROM accounts WHERE username=?", u.getName()).get(0);
        return Map.of("id", u.getName(), "name", row.get("surname"), "courseSection", row.get("course_section"), "admin", isAdmin(u), "student", hasRole(u, "STUDENT"), "faculty", hasRole(u, "FACULTY"), "staff", hasRole(u, "STAFF"));
    }
    @PostMapping("/signup") @Transactional Map<String, String> signup(@RequestBody SignUp f) {
        String surname = clean(f.surname()), section = clean(f.courseSection()), email = clean(f.email()).toLowerCase(Locale.ROOT);
        if (!surname.matches("[\\p{L}][\\p{L} .'-]{0,78}") || !section.matches("[\\p{L}\\p{N} .&/-]{2,79}") || f.password() == null || f.password().length() < 8 || !email.isEmpty() && !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) throw bad("Enter a valid surname, course/year and section, optional email, and password of at least 8 characters");
        String base = CampusHubApplication.studentId(surname, section), id = base;
        for (int n = 2; db.queryForObject("SELECT COUNT(*) FROM accounts WHERE username=?", Integer.class, id) > 0; n++) {
            String suffix = "-" + n;
            id = CampusHubApplication.studentId(base, n);
        }
        db.update("INSERT INTO accounts(username,password_hash,full_name,email,surname,course_section,status) VALUES(?,?,?,?,?,?, 'PENDING')", id, encoder.encode(f.password()), surname, email, surname, section);
        db.update("INSERT INTO account_roles(username,role) VALUES(?,'STUDENT')", id);
        return Map.of("message", "Student account created and is waiting for admin approval.", "accountId", id);
    }
    @GetMapping("/admin/accounts") @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')") List<Map<String, Object>> accounts() {
        var out = rows("SELECT DISTINCT a.username,a.surname,a.course_section,a.email,a.status,a.created_at FROM accounts a JOIN account_roles r ON a.username=r.username WHERE r.role IN ('STUDENT','STAFF','FACULTY','ADMIN') ORDER BY a.created_at DESC");
        out.forEach(a -> a.put("roles", db.queryForList("SELECT role FROM account_roles WHERE username=? AND role IN ('STUDENT','STAFF','FACULTY','ADMIN') ORDER BY role", String.class, a.get("username")))); return out;
    }
    @PostMapping("/admin/accounts") @Transactional @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')") Map<String, String> createAccount(@RequestBody SignUp f) {
        String surname=clean(f.surname()), section=clean(f.courseSection()), email=clean(f.email()).toLowerCase(Locale.ROOT), role=clean(f.role()).toUpperCase(Locale.ROOT);
        if (!surname.matches("[\\p{L}][\\p{L} .'-]{0,78}") || !section.matches("[\\p{L}\\p{N} .&/-]{2,79}") || f.password()==null || f.password().length()<8 || !email.isEmpty() && !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+") || !List.of("STUDENT", "STAFF", "FACULTY", "ADMIN").contains(role)) throw bad("Enter valid account details, choose a role, and use a password of at least 8 characters");
        String prefix = Map.of("STUDENT", "STU", "STAFF", "STF", "FACULTY", "FAC", "ADMIN", "ADM").get(role), id;
        if (role.equals("STUDENT")) {
            String base=CampusHubApplication.studentId(surname, section); id=base;
            for (int n=2; db.queryForObject("SELECT COUNT(*) FROM accounts WHERE username=?", Integer.class, id)>0; n++) id=CampusHubApplication.studentId(base,n);
        } else {
            do { id=prefix+"-"+UUID.randomUUID().toString().substring(0,8).toUpperCase(Locale.ROOT); } while (db.queryForObject("SELECT COUNT(*) FROM accounts WHERE username=?", Integer.class, id)>0);
        }
        db.update("INSERT INTO accounts(username,password_hash,full_name,email,surname,course_section,status) VALUES(?,?,?,?,?,?, 'PENDING')", id, encoder.encode(f.password()), surname, email, surname, section);
        db.update("INSERT INTO account_roles(username,role) VALUES(?,?)", id, role);
        return Map.of("message", role.toLowerCase(Locale.ROOT)+" account created and is waiting for admin approval.", "accountId", id);
    }
    @PatchMapping("/admin/accounts/{id}") @Transactional @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')") Map<String, Boolean> updateAccount(@PathVariable String id, @RequestBody AccountUpdate c) {
        if (c==null || c.status()==null || c.roles()==null) throw bad("Choose a status and at least one role");
        var roles = c.roles().stream().filter(Objects::nonNull).map(String::toUpperCase).distinct().toList();
        if (!List.of("PENDING", "ACTIVE", "REJECTED").contains(c.status().toUpperCase()) || roles.isEmpty() || !List.of("STUDENT", "STAFF", "FACULTY", "ADMIN").containsAll(roles)) throw bad("Choose a valid status and at least one role");
        int admins = db.queryForObject("SELECT COUNT(*) FROM accounts a JOIN account_roles r ON a.username=r.username WHERE a.status='ACTIVE' AND r.role='ADMIN'", Integer.class);
        boolean wasAdmin = db.queryForObject("SELECT COUNT(*) FROM accounts a JOIN account_roles r ON a.username=r.username WHERE a.username=? AND a.status='ACTIVE' AND r.role='ADMIN'", Integer.class, id) > 0;
        if (wasAdmin && admins == 1 && (!"ACTIVE".equalsIgnoreCase(c.status()) || !roles.contains("ADMIN"))) throw bad("Keep at least one active administrator");
        if (db.update("UPDATE accounts SET status=? WHERE username=?", c.status().toUpperCase(), id) == 0) throw bad("Account not found");
        db.update("DELETE FROM account_roles WHERE username=?", id); roles.forEach(r -> db.update("INSERT INTO account_roles(username,role) VALUES(?,?)", id, r));
        if (!"ACTIVE".equalsIgnoreCase(c.status()) || Collections.disjoint(roles, List.of("STAFF", "FACULTY"))) db.update("UPDATE tickets SET assignee=NULL WHERE assignee=?", id);
        return Map.of("ok", true);
    }

    @GetMapping("/equipment") List<Map<String, Object>> equipment(Authentication u) {
        return isAdmin(u) ? rows("SELECT l.id,l.item_name,l.course_section,l.borrower,a.surname AS borrower_surname,l.status,l.borrowed_at,l.returned_at FROM equipment_loans l LEFT JOIN accounts a ON a.username=l.borrower ORDER BY l.id DESC")
                : rows("SELECT id,item_name,course_section,borrower,status,borrowed_at,returned_at FROM equipment_loans WHERE borrower=? ORDER BY id DESC", u.getName());
    }
    @PostMapping(value="/equipment/borrow", consumes=MediaType.MULTIPART_FORM_DATA_VALUE) Map<String, Object> borrow(@RequestParam String itemName, @RequestParam String courseSection, @RequestParam MultipartFile photo, Authentication u) {
        photoCheck(photo); if (clean(itemName).isBlank() || clean(itemName).length() > 120 || clean(courseSection).isBlank() || clean(courseSection).length() > 80) throw bad("Enter an item name and course/year & section");
        db.update("INSERT INTO equipment_loans(item_name,course_section,borrower,borrow_photo,borrow_mime) VALUES(?,?,?,?,?)", clean(itemName), clean(courseSection), u.getName(), bytes(photo), photo.getContentType());
        return Map.of("ok", true);
    }
    @PostMapping(value="/equipment/{id}/return", consumes=MediaType.MULTIPART_FORM_DATA_VALUE) Map<String, Object> giveBack(@PathVariable long id, @RequestParam MultipartFile photo, Authentication u) {
        photoCheck(photo); if (db.update("UPDATE equipment_loans SET status='RETURNED',returned_at=CURRENT_TIMESTAMP,return_photo=?,return_mime=? WHERE id=? AND status='BORROWED' AND (?=TRUE OR borrower=?)", bytes(photo), photo.getContentType(), id, isAdmin(u), u.getName()) == 0) throw bad("Borrow record not found or not assigned to you"); return Map.of("ok", true);
    }
    @GetMapping("/equipment/{id}/photo") ResponseEntity<byte[]> photo(@PathVariable long id, @RequestParam String phase, Authentication u) {
        if (!List.of("borrow", "return").contains(phase.toLowerCase())) throw bad("Invalid photo type");
        var rows = db.queryForList("SELECT borrower," + (phase.equalsIgnoreCase("borrow") ? "borrow_photo,borrow_mime" : "return_photo,return_mime") + " FROM equipment_loans WHERE id=?", id);
        if (rows.isEmpty() || !isAdmin(u) && !u.getName().equals(rows.get(0).get("borrower"))) throw bad("Photo not found");
        var row = rows.get(0); byte[] image = (byte[]) row.get(phase.equalsIgnoreCase("borrow") ? "borrow_photo" : "return_photo");
        if (image == null) throw bad("Photo not found");
        return ResponseEntity.ok().contentType(MediaType.parseMediaType((String) row.get(phase.equalsIgnoreCase("borrow") ? "borrow_mime" : "return_mime"))).body(image);
    }
    @GetMapping("/notices") @org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('STUDENT','STAFF','FACULTY','ADMIN')") List<Map<String, Object>> notices(Authentication u) {
        if (hasRole(u, "STUDENT") && !isAdmin(u) && !hasRole(u, "FACULTY") && !hasRole(u, "STAFF")) {
            return rows("SELECT n.* FROM notices n WHERE n.expires>=CURRENT_DATE AND n.target_role IN ('ALL','STUDENT') AND EXISTS (SELECT 1 FROM account_roles r WHERE r.username=n.author AND r.role='ADMIN') ORDER BY n.id DESC");
        }
        var roles = roles(u); return rows("SELECT n.* FROM notices n WHERE n.expires>=CURRENT_DATE AND (n.target_role='ALL' OR n.target_role IN (" + String.join(",", Collections.nCopies(roles.size(), "?")) + ")) AND EXISTS (SELECT 1 FROM account_roles r WHERE r.username=n.author AND r.role='ADMIN') ORDER BY n.id DESC", roles.toArray());
    }
    @PostMapping("/notices") @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')") Map<String, Object> postNotice(@RequestBody Notice n, Authentication u) {
        if (!List.of("ALL", "STUDENT", "STAFF", "FACULTY", "ADMIN").contains(n.targetRole().toUpperCase())) throw bad("Choose a valid audience");
        db.update("INSERT INTO notices(title,body,expires,author,target_role) VALUES(?,?,?,?,?)", n.title(), n.body(), n.expires(), u.getName(), n.targetRole().toUpperCase());
        var audience = n.targetRole().equalsIgnoreCase("ALL") ? db.queryForList("SELECT username FROM accounts WHERE status='ACTIVE'", String.class) : db.queryForList("SELECT a.username FROM accounts a JOIN account_roles r ON a.username=r.username WHERE a.status='ACTIVE' AND r.role=?", String.class, n.targetRole().toUpperCase());
        audience.forEach(name -> db.update("INSERT INTO notifications(username,message) VALUES(?,?)", name, "New notice: " + n.title())); return Map.of("ok", true);
    }
    @GetMapping("/lost") List<Map<String, Object>> lost() { return rows("SELECT * FROM lost_items ORDER BY id DESC"); }
    @PostMapping("/lost") Map<String, Object> report(@RequestBody LostItem item, Authentication u) {
        if (!List.of("LOST", "FOUND").contains(item.kind().toUpperCase())) throw bad("Choose Lost or Found");
        db.update("INSERT INTO lost_items(kind,description,photo_url,owner) VALUES(?,?,?,?)", item.kind().toUpperCase(), item.description(), item.photoUrl(), u.getName()); return Map.of("ok", true);
    }
    @PatchMapping("/lost/{id}/match") @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')") Map<String, Object> match(@PathVariable long id) {
        var owners = db.queryForList("SELECT owner FROM lost_items WHERE id=?", String.class, id); if (owners.isEmpty()) throw bad("Report not found");
        db.update("UPDATE lost_items SET status='MATCHED' WHERE id=?", id); db.update("INSERT INTO notifications(username,message) VALUES(?,?)", owners.get(0), "Your lost and found report has a possible match."); return Map.of("ok", true);
    }
    @GetMapping("/tickets") List<Map<String, Object>> tickets(Authentication u) {
        var out = isAdmin(u) ? rows("SELECT * FROM tickets ORDER BY id DESC") : rows("SELECT * FROM tickets WHERE requester=? ORDER BY id DESC", u.getName());
        if (isAdmin(u)) out.forEach(t -> t.put("reports", rows("SELECT reporter,report,created_at FROM ticket_reports WHERE ticket_id=? ORDER BY created_at DESC", t.get("id"))));
        return out;
    }
    @GetMapping("/admin/assignees") @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')") List<Map<String, Object>> assignees() {
        var out = rows("SELECT DISTINCT a.username,a.surname,a.course_section FROM accounts a JOIN account_roles r ON a.username=r.username WHERE a.status='ACTIVE' AND r.role IN ('STAFF','FACULTY') ORDER BY a.surname,a.username");
        out.forEach(a -> a.put("roles", db.queryForList("SELECT role FROM account_roles WHERE username=? AND role IN ('STAFF','FACULTY') ORDER BY role", String.class, a.get("username")))); return out;
    }
    @GetMapping("/my-tasks") @org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('STAFF','FACULTY')") List<Map<String, Object>> myTasks(Authentication u) {
        var out = rows("SELECT id,issue,requester,assignee,status FROM tickets WHERE assignee=? ORDER BY id DESC", u.getName());
        out.forEach(t -> t.put("reports", rows("SELECT report,created_at FROM ticket_reports WHERE ticket_id=? AND reporter=? ORDER BY created_at DESC", t.get("id"), u.getName()))); return out;
    }
    @PostMapping("/tickets") Map<String, Object> ticket(@RequestBody Ticket t, Authentication u) {
        String issue=clean(t.issue()); if (issue.isBlank() || issue.length()>1000) throw bad("Enter a complaint or maintenance issue under 1000 characters");
        db.update("INSERT INTO tickets(issue,requester) VALUES(?,?)", issue, u.getName()); return Map.of("ok", true);
    }
    @PatchMapping("/tickets/{id}") @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')") Map<String, Object> updateTicket(@PathVariable long id, @RequestBody TicketUpdate t) {
        if (t==null || t.status()==null || !List.of("OPEN", "IN PROGRESS", "REPORT_SUBMITTED", "RESOLVED").contains(t.status().toUpperCase())) throw bad("Invalid ticket status");
        String assignee=clean(t.assignee());
        if (!assignee.isEmpty() && db.queryForObject("SELECT COUNT(*) FROM accounts a JOIN account_roles r ON a.username=r.username WHERE a.username=? AND a.status='ACTIVE' AND r.role IN ('STAFF','FACULTY')", Integer.class, assignee)==0) throw bad("Assign the request to an active staff or faculty account");
        if (db.update("UPDATE tickets SET status=?,assignee=? WHERE id=?", t.status().toUpperCase(), assignee.isEmpty()?null:assignee, id) == 0) throw bad("Ticket not found"); return Map.of("ok", true);
    }
    @PostMapping("/tickets/{id}/reports") @Transactional @org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('STAFF','FACULTY')") Map<String, Object> submitTaskReport(@PathVariable long id, @RequestBody TaskReport r, Authentication u) {
        String report=clean(r.report()); if (report.isBlank() || report.length()>2000) throw bad("Write a report up to 2000 characters");
        int assigned=db.queryForObject("SELECT COUNT(*) FROM tickets WHERE id=? AND assignee=? AND status<>'RESOLVED'", Integer.class, id, u.getName());
        if (assigned==0) throw bad("This task is not assigned to your account or has already been resolved");
        db.update("INSERT INTO ticket_reports(ticket_id,reporter,report) VALUES(?,?,?)", id, u.getName(), report);
        db.update("UPDATE tickets SET status='REPORT_SUBMITTED' WHERE id=?", id); return Map.of("ok", true);
    }
    @GetMapping("/notifications") @org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('STAFF','FACULTY','ADMIN')") List<Map<String, Object>> notifications(Authentication u) { return rows("SELECT * FROM notifications WHERE username=? ORDER BY id DESC", u.getName()); }

    private byte[] bytes(MultipartFile file) { try { return file.getBytes(); } catch (Exception e) { throw bad("Could not read uploaded photo"); } }
    private void photoCheck(MultipartFile photo) {
        byte[] b=bytes(photo); String type=photo.getContentType();
        boolean valid=type!=null && switch(type) {
            case "image/jpeg" -> b.length>3 && (b[0]&255)==255 && (b[1]&255)==216 && (b[2]&255)==255;
            case "image/png" -> b.length>8 && (b[0]&255)==137 && b[1]==80 && b[2]==78 && b[3]==71;
            case "image/webp" -> b.length>12 && new String(b,0,4).equals("RIFF") && new String(b,8,4).equals("WEBP");
            default -> false;
        };
        if (photo.isEmpty() || photo.getSize()>5_000_000 || !valid) throw bad("Upload a valid JPEG, PNG, or WebP photo under 5 MB");
    }
    private String clean(String value) { return value == null ? "" : value.trim(); }
    private boolean isAdmin(Authentication u) { return hasRole(u, "ADMIN"); }
    private boolean hasRole(Authentication u, String role) { return u.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_" + role)); }
    private List<String> roles(Authentication u) { return u.getAuthorities().stream().map(a -> a.getAuthority().replace("ROLE_", "")).sorted().toList(); }
    private List<Map<String, Object>> rows(String sql, Object... args) { return db.queryForList(sql, args).stream().map(row -> { Map<String, Object> lower = new LinkedHashMap<>(); row.forEach((key, value) -> lower.put(key.toLowerCase(Locale.ROOT), value)); return lower; }).toList(); }
    private ResponseStatusException bad(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
    record SignUp(String surname, String courseSection, String email, String password, String role) {}
    record AccountUpdate(String status, List<String> roles) {}
    record Notice(String title, String body, LocalDate expires, String targetRole) {}
    record LostItem(String kind, String description, String photoUrl) {}
    record Ticket(String issue) {}
    record TicketUpdate(String status, String assignee) {}
    record TaskReport(String report) {}
}
