# TaskPilot

An intelligent task scheduling and dependency-based priority recommendation system (JavaFX).

## Run it

You need **JDK 17 or newer** and **Maven**. From this folder:

```
mvn javafx:run
```

Maven downloads JavaFX 21 the first time. In IntelliJ or Eclipse, open the folder as a Maven project and run `taskpilot.App`.

Tasks are saved to `~/.taskpilot/tasks.tsv` (the app starts with sample tasks the first time). Delete that file to reset.

## Where things are

| Proposal item | File |
|---|---|
| ArrayList of tasks, local storage | `AppModel.java`, `storage/TaskStore.java` |
| Graph (adjacency list), traversal, topological sort, cycle detection, ranking | `logic/TaskGraph.java` |
| Own priority queue ADT (binary heap) and merge sort | `ds/` |
| Explainable next-task recommendation | `logic/Recommender.java` |
| Task, priority, category, status | `model/` |
| Up Next, All Tasks, Dependencies, Sequence screens | `ui/*View.java` |
| Add/edit sheet with circular-dependency warning | `ui/TaskDialog.java` |
| All colors, radii, fonts | `src/main/resources/taskpilot/style.css` |

## Complexity (V = tasks, E = prerequisite links)

- Topological order (Kahn's algorithm): O(V + E), plus O(V log V) for the binary heap
- Cycle detection (depth-first search): O(V + E)
- Ranking ready tasks: O(V log V + E)
- Heap add / poll: O(log V)
- Merge sort: O(n log n) time, O(n) extra space
- Search by title: O(V)

## Ranking rule

Among ready tasks: higher priority first, then earlier deadline, then title. A task is ready when every prerequisite is completed.

## Overdue tasks

An unfinished task whose deadline is before today is overdue. It is shown with red date text ("Overdue · Sun, Dec 13"), an Overdue chip in All Tasks, an Overdue filter, an Overdue count on Up Next, and "Overdue by N days" in the recommendation. A completed task is never overdue, and a task due today is not overdue yet. Overdue does not change the ranking rule.

## Editing rules

- No circular dependencies.
- A completed task never has an unfinished prerequisite, so undo dependent tasks first.
- Deleting a task removes it from other tasks' prerequisites.
- If the save file is damaged, a `tasks.tsv.backup-*` copy is made and a warning is shown.

## Build the executable

```
mvn clean package
java -jar target/taskpilot-1.0.0.jar
```

The JAR includes JavaFX for the operating system it was built on, so build on Windows for Windows. The computer running it needs Java 17 or newer.

## Build the Windows .exe

Run `build-exe.bat` on Windows. The app is `dist\TaskPilot\TaskPilot.exe`.
Share the whole `dist\TaskPilot` folder; it includes its own Java runtime.

## Build the Mac app

Run this on a Mac (the app must be built on the operating system it will run on). You need JDK 17 or newer and Maven (for example `brew install openjdk maven`).

```
chmod +x build-mac.command
./build-mac.command
```

The app is `dist/TaskPilot.app`, and `dist/TaskPilot-mac-arm64.zip` (Apple Silicon) or `dist/TaskPilot-mac-x86_64.zip` (Intel) is ready to share. An app built on Apple Silicon runs only on Apple Silicon, and one built on Intel runs only on Intel.

The app is not signed, so on another Mac the first launch is blocked. Right-click the app, choose Open, then Open again. If it still says the app is damaged, run `xattr -dr com.apple.quarantine TaskPilot.app` in Terminal.
