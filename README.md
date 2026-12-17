# Cab Service Management System

A Java web application for running a small cab service. Customers register and book rides. Management assigns drivers, tracks bookings and manages customers and drivers.

## Features

**Customer**
- Register and log in
- Request a ride by entering pickup and drop-off locations and choosing a priced ride package (each package belongs to a vehicle type: car, bike, van or tuk)
- View booking history and receipts

**Management**
- Dashboard for bookings, customers and drivers
- Add, edit and delete customers and drivers
- Assign an available driver to a pending booking and mark it completed or rejected

Login is shared. The `LoginServlet` checks the customer table first, then the management table, and redirects to the matching dashboard.

## Tech stack

- Java 11, Jakarta EE 10 (Servlets and JSP)
- MySQL 8 through JDBC (`mysql-connector-java` 8.0.33)
- Maven, packaged as a WAR
- Apache Tomcat 10.1 or later (Tomcat 10 or later is required for the `jakarta.*` namespace)

## Project structure

```
src/main/java/com/cabService/
  controller/   servlets (login, register, booking, driver, receipt, ...)
  dao/          database access (BookingDAO, CustomerDAO, DriverDAO, ...)
  model/        Booking, Driver, User
src/main/webapp/
  pages/        JSP views
  WEB-INF/      web.xml
db.txt          MySQL schema
```

## Setup

1. Create a `cabservice` database, then run `db.txt` in MySQL. It creates `Customers`, `Management`, `Drivers` and `Bookings`. Also create the `RidePackages` table described under Known limitations and add some packages.
2. Add at least one row to the `Management` table so you can log in as a manager.
3. Set your database credentials in `src/main/java/com/cabService/dao/DBConnection.java`. The defaults are `jdbc:mysql://localhost:3306/cabservice`, user `root` and password `admin`.
4. Build the WAR.

   ```bash
   mvn clean package
   ```

5. Deploy `target/cab-service-1.0-SNAPSHOT.war` to Tomcat. The context path is `/cab-service`, so the app is at `http://localhost:8080/cab-service/`. You can also run it from NetBeans.

## Booking status flow

`Pending` -> `Assigned` (a driver is assigned and marked `Assigned`) -> `Completed`. A booking can also be `Rejected`.

## Known limitations

- Database credentials are hardcoded in `DBConnection.java`. Move them to environment variables or a config file for any real deployment.
- Passwords appear to be stored and compared as plain text. The code has no hashing. Add bcrypt or similar before real use.
- `db.txt` is out of date. The ride request page, booking management page and receipts all use a `RidePackages` table (`PackageID`, `VehicleType`, `PackageName`, `Price`) and a `Bookings.PackageID` column. Neither is in `db.txt`, so add them before booking rides.
