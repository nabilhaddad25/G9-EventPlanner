# EventPlanner – Prototype (Group 9)

Software Engineering 203.3140 · Assignment 2 · **Part D – working prototype**

A JavaFX client (Hebrew, right-to-left) and an OCSF server connected to a **MySQL** database. The client and the server talk through **OCSF**:

| Requirement (Part D) | Where |
|---|---|
| 1. Basic server connected to a skeleton database with a vendors table (at least 6) | `server` module: `EventPlannerServer` (OCSF) + `VendorRepository` (JDBC) → MySQL database `eventplanner`, table `vendors` with 12 vendors (`docs/vendors.sql`) |
| 2. Client that runs against the server and communicates with the database | `client` module – every list and every update goes through the server to MySQL |
| i. Show the vendor list | Vendor table: ID, vendor (name, ★ sponsored, service types, city), status, and **all contact details** (person, phone, e-mail, address). Search, filters, sortable columns. |
| ii. Select a vendor and edit its contact details | Editor panel: contact person, phone, e-mail, address, checked while you type |
| iii. Send an update request to the server | **"שליחת עדכון לשרת"** button (or Enter in a field / Ctrl+S / ⌘S) → `UPDATE_VENDOR_CONTACT` → the server runs `UPDATE vendors ...` in MySQL |
| iv. Show the updated vendor list | After the server confirms, the list is reloaded **from the server** and the updated row flashes green. Every other open client also receives the new list. |
| Graphical user interface | JavaFX + FXML + CSS |

---

## 1. Open the project

You need **JDK 17 or newer** (21 recommended) and **MySQL Server 8** with **MySQL Workbench**. Internet is needed the first time, for Maven to download JavaFX and the MySQL driver.

**IntelliJ IDEA**

1. **File → Open…** → select the `EventPlannerPrototype` folder (the one containing the root `pom.xml`) → **Open as Project** → **Trust Project**.
2. Wait for the Maven import to finish (progress bar at the bottom). The project has 3 modules: `common`, `client` and `server`.
3. If IntelliJ asks for an SDK: **File → Project Structure → Project → SDK** → choose JDK 17+.

**Eclipse**

1. **File → Import… → Maven → Existing Maven Projects** → **Root Directory:** the `EventPlannerPrototype` folder → keep all `pom.xml` files selected → **Finish**.
2. If a project shows errors after the import: right-click it → **Maven → Update Project… → OK**.

## 2. Run

### 2.1 Prepare MySQL (once per computer)

1. In **MySQL Workbench**, open `docs/vendors.sql` (**File → Open SQL Script…**) and run it (yellow lightning button). This creates the `eventplanner` database with the `vendors` table and 12 vendors.
2. In the same connection, create the database user the server connects with:

   ```sql
   CREATE USER 'eventplanner'@'localhost' IDENTIFIED BY '<password>';
   GRANT ALL PRIVILEGES ON eventplanner.* TO 'eventplanner'@'localhost';
   ```

   The user name and password must match the constants `USER` and `PASSWORD` in `server/src/main/java/com/eventplanner/server/VendorRepository.java`.

> To reset the data before a demo, run `docs/vendors.sql` again.

### 2.2 Start the server and the client

1. **Server:** right-click `server/src/main/java/com/eventplanner/server/ServerMain.java` → **Run As → Java Application** (Eclipse) / **Run** (IntelliJ). The console shows `Server listening on port 3000`.
2. **Client:** run **`2 - Client (GUI)`** (IntelliJ), or right-click `client/.../Launcher.java` → Run → **התחברות לשרת** (default: `localhost`, port `3000`).

> ⚠️ Always start the client from **`Launcher`**, not from `EventPlannerApp`. Running a class that extends `Application` directly fails with *"JavaFX runtime components are missing"*.

> ⚠️ Only one server can listen on port 3000. If you get `BindException: Address already in use`, stop the server that is already running.

**Two clients at once** (shows that an update reaches every workstation): run the client again. In IntelliJ, if it offers to stop the first one, open **Edit Configurations → 2 - Client (GUI) → Modify options → Allow multiple instances**. In Eclipse, just run `Launcher` again.

## 3. Demo script (class presentation, 10/12/26)

Before the demo: run `docs/vendors.sql` again in Workbench, so the data is back to the original 12 vendors.

1. Start the server, start the client, connect → **12 vendors** are shown, loaded from MySQL. That's requirement i (at least 6 are needed).
2. Show the search and filters: type `חיפה`, choose service type **תקליטן**, then **ניקוי סינון**. Point out the sponsored vendors (★) and the status badges.
3. Select **דיג'יי אלון** → the editor opens with its details.
4. Change the phone to `0529998877` (select all the text in the field first, Ctrl+A) and the e-mail to something invalid → the error appears immediately and the send button is disabled. Fix the e-mail.
5. Click **שליחת עדכון לשרת** → a success message appears, the row flashes green, and the table shows the new phone (`052-9998877`, formatted by the system). Change a field that is easy to spot, such as the phone or the contact person, so the grader sees the change in the list immediately.
6. In **MySQL Workbench** run `SELECT * FROM eventplanner.vendors;` → the vendor's row shows the new phone. The change was saved in the database, not only in the GUI.
7. (Optional) With two clients open, the second window updates by itself.
8. (Optional) Stop the server → the client shows "disconnected" and keeps the form. Start the server again and click **התחברות מחדש**.

### Keyboard shortcuts

| Windows | Mac | Action |
|---|---|---|
| Enter in a contact field / Ctrl+S | Enter / ⌘S (Ctrl+S also works) | Send the update to the server |
| F5 / Ctrl+R | ⌘R (or fn+F5) | Reload the vendor list from the server |
| Ctrl+F | ⌘F | Jump to the search box |

## 4. Project structure

```
EventPlannerPrototype/
├── pom.xml                         parent (Java 17, JavaFX 21)
├── common/                         SHARED by client and server - entities + protocol
│   └── com/eventplanner/common/
│       ├── entity/       Vendor, ContactDetails, ServiceType, VendorStatus       «Entity»
│       ├── protocol/     Message, MessageType, UpdateContactRequest
│       └── validation/   ContactValidator, ContactField   (same rules on client and server)
├── client/
│   ├── ocsf/client/AbstractClient                                                OCSF
│   └── com/eventplanner/client/
│       ├── Launcher, EventPlannerApp                                            start-up
│       ├── control/   EventPlannerClient (extends AbstractClient; Singleton + Observer)  «Control»
│       │              ServerResponseListener (observer interface)
│       └── boundary/  ConnectController, VendorManagementController,           «Boundary»
│                      SceneNavigator, Dialogs
│       resources/com/eventplanner/client/view/  connect.fxml, vendor_management.fxml, styles.css
├── server/                         OCSF server connected to MySQL
│   ├── ocsf/server/AbstractServer, ConnectionToClient                           OCSF
│   └── com/eventplanner/server/
│       ├── ServerMain                 start-up (port 3000)
│       ├── EventPlannerServer         (extends AbstractServer)                  «Control»
│       └── VendorRepository           JDBC access to the vendors table (DAO)    «Control»
├── docs/vendors.sql                MySQL schema + 12 vendors - run it once in Workbench
└── .run/                           IntelliJ run configurations
```

Design patterns used in the client: **Singleton** (`EventPlannerClient.getInstance()`) and **Observer** (`ServerResponseListener`). OCSF delivers messages on a background thread, and `EventPlannerClient` passes them to the screens on the JavaFX thread with `Platform.runLater`.

Design pattern used in the server: **Repository (DAO)** – `VendorRepository` keeps all the SQL in one place, so `EventPlannerServer` never writes SQL itself. As in the class table, the repositories belong to the **Control** tier.

### Client ↔ server protocol

Every object sent in either direction is a `com.eventplanner.common.protocol.Message`:

| Client sends | Server replies |
|---|---|
| `GET_ALL_VENDORS` | to the sender: `VENDOR_LIST` with all vendors from MySQL |
| `UPDATE_VENDOR_CONTACT` (payload `UpdateContactRequest`) | 1. normalize + validate with `ContactValidator` (same rules as the client)<br>2. invalid → `UPDATE_FAILED` with the reason<br>3. `UPDATE vendors SET contact_name=?, phone=?, email=?, address=? WHERE id=?`<br>4. 0 rows updated → `UPDATE_FAILED` ("vendor not found")<br>5. success → `UPDATE_SUCCESS` to the sender, **then** `VENDOR_LIST` to all connected clients |
| anything else | `ERROR` with the reason |

If the database is not reachable, the server answers `ERROR` / `UPDATE_FAILED` instead of crashing.

## 5. About OCSF

`ocsf.client.AbstractClient` and `ocsf.server.*` here are small implementations with the **same API** as the course's OCSF (`openConnection`, `sendToServer`, `closeConnection`, `handleMessageFromServer`, `listen`, `sendToAllClients`, …). They let the project build and run immediately. If you must use the OCSF files the course provided, delete `client/src/main/java/ocsf` and `server/src/main/java/ocsf` and put the course's `ocsf.client` and `ocsf.server` packages there. `EventPlannerClient` and `EventPlannerServer` use only the standard API, so nothing else changes. If the course's package name is different, only the `import` lines in `EventPlannerClient.java` and `EventPlannerServer.java` change.

## 6. Troubleshooting

| Problem | Fix |
|---|---|
| `JavaFX runtime components are missing` | Run `Launcher`, not `EventPlannerApp`. |
| Warning `Unsupported JavaFX configuration: classes were loaded from 'unnamed module'` | Harmless (the project uses the class path, not Java modules). Ignore it. |
| `Cannot resolve symbol javafx` / red imports | IntelliJ: Maven tool window → **Reload All Maven Projects**. Eclipse: right-click the project → **Maven → Update Project…**. Check that the JDK is 17+. |
| "לא ניתן להתחבר לשרת" | Start the server first; check the host and port. On another computer, use the server's LAN IP and allow port 3000 in the firewall. |
| `BindException: Address already in use` | A server is already running on port 3000 – stop it (red square in the console) and start `ServerMain` again. |
| `Access denied for user 'eventplanner'@'localhost'` | Create the MySQL user (section 2.1), and check that `USER` / `PASSWORD` in `VendorRepository` match it. |
| `Communications link failure` / `Connection refused` from MySQL | MySQL Server is not running – start it (Windows: **Services → MySQL80 → Start**). |
| `Unknown database 'eventplanner'` | Run `docs/vendors.sql` in Workbench (section 2.1). |
| Hebrew shows as `???` in the console | IntelliJ: **Settings → Editor → File Encodings → UTF-8**. Eclipse: **Window → Preferences → General → Workspace → Text file encoding → UTF-8**. |