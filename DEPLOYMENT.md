# Deployment & Production Guide

This document outlines the steps to build, package, and deploy the Smart Task Manager in a production environment.

## 📦 1. Building the Fat JAR

The project uses the `maven-shade-plugin` to package all dependencies into a single executable JAR.

```bash
mvn clean package
```
Verify the output in `target/smart-task-manager-1.0-SNAPSHOT.jar`.

---

## 🚀 2. Local Execution (Standalone)

You can run the application using the standard Java runtime.

```bash
java -jar target/smart-task-manager-1.0-SNAPSHOT.jar
```

### Environment Overrides
Override any property using environment variables:
```bash
# Windows
set APP_DATA_FILE=C:\data\project.json
java -jar app.jar

# Linux/macOS
export APP_DATA_FILE=/var/lib/taskmanager/tasks.json
java -jar app.jar
```

---

## 🐳 3. Docker Deployment (Recommended)

For containerized environments, use the provided Docker integration.

### Build the Image
```bash
docker build -t smart-task-manager:latest .
```

### Deploy with Persistence
The `docker-compose.yml` mounts a local `./data` directory to preserve your tasks across container restarts.

```bash
docker-compose up -d
```

---

## 🛡️ 4. Security & Hardening

1.  **File Permissions**: Ensure the `data/` and `logs/` directories have restricted access (`chmod 700` on Linux).
2.  **Input Sanitization**: The CLI automatically filters shell-injection characters (`< > | ; &`).
3.  **Audit Logs**: Log rotation is configured for 30 days. Monitor `logs/smart-task-manager.log` for any `ERROR` level entries.
4.  **Graceful Shutdown**: The application uses a shutdown hook to save data upon receiving a `SIGTERM` or `SIGINT`. Avoid using `kill -9` if possible.

---

## 📈 5. Monitoring & Maintenance

-   **Backups**: Periodically copy the `task_database.json` to a remote location.
-   **Log Analysis**: Use `grep` or Logstash to monitor the `AnalyticsEngine` output for performance bottlenecks.
-   **Version Migration**: If the task schema changes, backup your current database before launching a new version.
