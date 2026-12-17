# Campus Hub

Campus Hub is a Java 17 / Spring Boot app for student accounts, equipment loans, lost and found, notices, and maintenance requests.

## Run on this computer

Open this folder in VS Code with the Java Extension Pack, then run `CampusHubApplication.java`. Or run `mvn spring-boot:run` from this folder. On this computer open [http://localhost:8081](http://localhost:8081).

Local demo accounts: `student`, `faculty`, `staff`, and `admin`. Password: `campus123`. These demo accounts are created only outside the production profile.

## Open it on a phone

1. Start the app on the computer.
2. Connect the phone and computer to the same Wi-Fi network.
3. On Windows, run `ipconfig` and find the Wi-Fi **IPv4 Address**.
4. On the phone, open `http://<that-address>:8081` (for example, `http://192.168.1.55:8081`).
5. If Windows asks, allow Java on **Private networks**. If the phone still cannot connect, Windows Firewall may need a private-network inbound rule for TCP port 8081.

This address works only while the computer is running the app and both devices are on the same network. It is not a public internet link. The H2 database console is disabled while LAN access is enabled.

## Accounts and features

New student signups and accounts created by an admin start pending and cannot sign in until an admin approves them. Student IDs use the surname and course/year/section (for example, `STU-GERALDEZ-BSIT-3-1`); a number is added if the ID is already used. Admins can create student, staff, faculty, and admin accounts, approve or reject accounts, and manage roles. Students see admin announcements and their own current borrowing, and can use lost and found and maintenance requests. Admins see the full equipment loan list and can assign maintenance requests to active staff or faculty accounts. Assigned staff and faculty see their task list first after login and can submit task reports for admins to review. Equipment borrow and return each require a JPEG, PNG, or WebP photo under 5 MB.

Data is stored in `data/campus-v6`; it was copied from `campus-v5` to preserve existing records, leaving the original database unchanged.

## Deploy for phone access without this computer

The root `Dockerfile` is ready for a Java 17 host. The container uses a fresh database; the computer's local database and accounts are intentionally excluded from the image.

For a short demo, Railway's Free plan includes a persistent volume, but its app can sleep while idle and has a monthly usage limit. To keep the link awake, choose a paid always-on plan. Render's free web services do not support persistent disks, so do not use one with this file-based database.

On Railway:

1. Put this project in a GitHub repository and connect that repository to Railway, or deploy it with Railway's CLI.
2. Create a volume mounted at `/data`.
3. Add these service variables in Railway's private Variables page:
   - `SPRING_PROFILES_ACTIVE` = `prod`
   - `CAMPUS_DB_URL` = `jdbc:h2:file:/data/campus-hub;DB_CLOSE_ON_EXIT=FALSE`
   - `CAMPUS_ADMIN_ID` = a new admin ID you choose
   - `CAMPUS_ADMIN_PASSWORD` = a new password with at least 12 characters
4. Deploy and generate a public domain in the service's Networking settings. Open that HTTPS link on the phone.

Do not publish local `data/` files or use the local demo password on the public site. The production profile does not create demo users; the admin account is created from the two private variables above. Keep the volume attached so accounts and uploaded equipment photos survive redeploys.
