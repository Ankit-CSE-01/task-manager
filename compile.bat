@echo off
echo ===== Java Version =====
javac -version
echo.
echo ===== Compiling Sources =====
if not exist "out\classes" mkdir out\classes

javac --release 17 -d out\classes ^
  src\main\java\com\taskmanager\model\Priority.java ^
  src\main\java\com\taskmanager\model\Status.java ^
  src\main\java\com\taskmanager\model\Task.java ^
  src\main\java\com\taskmanager\core\TaskManager.java ^
  src\main\java\com\taskmanager\search\TaskSearchEngine.java ^
  src\main\java\com\taskmanager\analytics\TaskAnalytics.java ^
  src\main\java\com\taskmanager\storage\TaskStorage.java ^
  src\main\java\com\taskmanager\ui\TaskManagerCLI.java

if %ERRORLEVEL% EQU 0 (
    echo.
    echo ===== Compilation SUCCESSFUL =====
) else (
    echo.
    echo ===== Compilation FAILED =====
    exit /b 1
)
