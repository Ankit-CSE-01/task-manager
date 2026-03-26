# User Manual

Welcome to the Smart Task Manager v2.0! This guide provides detailed instructions on how to use the interactive console and command-line automation.

## 🖱️ Interactive Console UI

Launch the interface from your terminal:
```bash
mvn exec:java -Dexec.mainClass="com.taskmanager.ui.TaskManagerCLI"
```

### 📋 Main Menu Navigation
The dashboard is controlled via numeric inputs:
-   **[1] Add Task**: Prompt-based task creation (Name, Description, Priority, Deadline, Estimate).
-   **[2] View Tasks**: Lists all tasks in a color-coded table. **Red** indicates overdue tasks.
-   **[3] Set Dependencies**: Create connections between tasks. Example: *Task B* depends on *Task A*.
-   **[4] View Execution Plan**: Shows the exact order in which you should complete tasks to resolve all prerequisites.
-   **[5] Search**: Interactive keyword search with prefix matching and fuzzy support.
-   **[6] Run Scheduler**: Generates a project timeline based on your chosen algorithm.
-   **[7] Analytics**: View productivity trends and activity charts.
-   **[8] Export**: Save your project as a **PDF**, **Markdown**, or **CSV**.
-   **[0] Save & Exit**: Syncs all changes to `task_database.json` and closes the session.

---

## 🤖 Headless Automation

The system supports a non-interactive mode for scripted integration, CI/CD pipelines, or automated reporting.

### Command-Line Arguments
-   **`--headless`**: Starts the application without the menu. It will load data, run the default scheduler, and exit.
-   **`--load <path>`**: Loads a custom JSON database from a relative or absolute path.
-   **`--export <format>`**: Automatically exports the project data (future support).

Example Execution:
```bash
java -jar target/taskmanager.jar --headless --load my_project.json
```

---

## 📅 Scheduling Algorithms

-   **Earliest Deadline First (EDF)**: Prioritizes tasks that are due soonest. Best for deadline-driven environments.
-   **Priority-Based**: Strictly follows the **HIGH > MEDIUM > LOW** hierarchy.
-   **Critical Path Method (CPM)**: Visualizes the sequence of tasks that determines the total project duration.

---

## ⚙️ Advanced Settings & Backups

-   **Storage**: Data is stored in `task_database.json` using encrypted-ready Jackson serialization.
-   **Auto-Save**: The system automatically saves your state every **5 minutes** while the CLI is running.
-   **Backups**: Check the `backups/` directory for version-stamped project checkpoints.
-   **Logs**: Audit logs are available in `app_log.txt` for troubleshooting.
