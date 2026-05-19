# 🏢 Intelligent Multithreaded Elevator Simulator (Java SE)

An advanced, real-time, multi-threaded simulation of an $N$-floor building serviced by **2 independent elevators**. The system is built using a clean **Model-View-Controller (MVC)** architecture, concurrent thread execution, strict lock synchronization, and an optimized **LOOK/SCAN scheduling algorithm**.

This project provides an ultra-premium **Swing graphical user interface (Dark Mode)**, live statistics tracking, and synchronic thread-safe logging.

---

## ✨ Key Features

- **🧵 Concurrency & Multithreading**:
  - Independent thread loop executing per elevator cabin via an `ExecutorService` thread pool.
  - Asynchronous random passenger generation thread.
  - Synchronized queues and lock coordination using Java `ReentrantLock` structures.
- **🛡️ Deadlock-Free Architecture**:
  - Implementation of a strict global lock hierarchy (always lock the building first, then individual cabins) preventing ABBA concurrency deadlocks.
- **⚡ LOOK/SCAN Optimization Algorithm**:
  - A dynamic score-based dispatcher allocating requests to the closest elevator:
    $$\text{Score} = \text{Distance} + \text{Direction Penalty} + \text{Load Factor}$$
  - Elevators pick up intermediate passengers on their flight path in matching travel directions.
- **📁 Thread-Safe Stream I/O**:
  - Asynchronous journal logging streamed concurrently to `elevator_simulation.log` using buffered file writers.
- **🎨 Premium Dark Mode Dashboard**:
  - Double-buffered custom 2D drawings showing elevators moving smoothly pixel-by-pixel, metallic sliding doors, and visual passenger avatars (distinguishing standard residents from priority Gold VIPs).
  - Real-time KPI statistics panel tracking travel efficiency.
  - Real-time pending requests board.

---

## 🛠️ Project Structure

```
java_project_sin/
│
├── src/
│   ├── Main.java                        # Simulation Entrypoint
│   │
│   ├── model/                           # Layer: Model Entities
│   │   ├── Direction.java               # Enum [UP, DOWN, NONE]
│   │   ├── ElevatorState.java           # Enum [IDLE, MOVING, DOORS_OPENING, DOORS_OPEN, DOORS_CLOSING]
│   │   ├── Request.java                 # Immutable call request representation
│   │   ├── Passenger.java               # Abstract base passenger model
│   │   ├── Resident.java                # Concrete standard passenger
│   │   ├── VIPResident.java             # High-priority VIP passenger (visual golden accent)
│   │   ├── Elevator.java                # Thread-safe cabin state representation
│   │   └── Building.java                # Thread-safe building floor grid
│   │
│   ├── controller/                      # Layer: Logical Control & Algorithms
│   │   ├── LogManager.java              # Thread-safe buffered file journal logger
│   │   ├── ElevatorDispatcher.java      # Dispatcher strategy interface
│   │   ├── DistanceAndDirectionDispatcher.java # Scoring algorithm implementation
│   │   ├── ElevatorController.java      # Runnable executing on independent cabin threads
│   │   └── SimulationEngine.java        # Core Threadpool, Queue, & KPI orchestrator
│   │
│   └── view/                            # Layer: Graphical Interface Swing Component
│       ├── DashboardFrame.java          # Main window grid frame
│       ├── BuildingPanel.java           # Double-buffered smooth 2D elevator drawer
│       ├── StatsPanel.java              # KPI card grid
│       ├── ActiveRequestsPanel.java     # Live pending requests queue display
│       └── ControlPanel.java            # Slider speed control, Pause, & Manual inputs
│
├── bin/                                 # Compiled .class files
└── elevator_simulation.log              # Output physical event logs
```

---

## 🚀 How to Run the Project

### Prerequisites
- Java Development Kit (JDK) version 8 or higher installed on your system.

### Option 1: Running via Terminal / Command Line
1. Open your terminal (PowerShell, Command Prompt, or terminal) and navigate to the project directory:
   ```bash
   cd "c:\Users\AYOUB\Desktop\java_project_sin"
   ```
2. Compile the source code:
   ```bash
   javac -d bin -sourcepath src src/Main.java
   ```
3. Execute the simulation:
   ```bash
   java -cp bin Main
   ```

### Option 2: Running inside IntelliJ IDEA / VS Code
1. Open IntelliJ IDEA or VS Code.
2. Select **Open Project** and open the folder `c:\Users\AYOUB\Desktop\java_project_sin`.
3. Locate **`src/Main.java`** in the sidebar.
4. Click the green **Play (Run)** icon next to `public class Main` or right-click the file and select **Run 'Main'**.

---

## 🔒 Concurrency & Lock Hierarchy Details

To coordinate the multiple parallel execution threads safely, the application implements:
1. **Explicit Synchronization**: All shared memory updates on the building grid or elevator cabins are protected using `ReentrantLock` instances.
2. **Lock Acquisition Order**: To prevent ABBA deadlocks (where Thread A holds Lock 1 and waits for Lock 2, while Thread B holds Lock 2 and waits for Lock 1), all components follow a strict **Building-first, Elevator-second** hierarchy:
   ```java
   building.getLock().lock();
   elevator.getLock().lock();
   try {
       // Perform safe concurrent operations...
   } finally {
       elevator.getLock().unlock();
       building.getLock().unlock();
   }
   ```

---

## 📈 Live Simulation Screenshots



### Main Dark Mode Dashboard
<img width="1753" height="1006" alt="image" src="https://github.com/user-attachments/assets/7ab8a7bb-8674-4c2c-b368-bc4e8f676e85" />


### Use Case Model
<img width="1158" height="432" alt="image" src="https://github.com/user-attachments/assets/36debf1c-e9e7-418a-82c4-99d0d5fc8a52" />


### Class Architecture Diagram
<img width="636" height="860" alt="image" src="https://github.com/user-attachments/assets/ee73b3df-a08e-45a3-a491-c2b3397b2f7a" />


---

## 📜 Authors
- **Ayoub** - *Department of Computer Science & Digital Systems Engineering*
