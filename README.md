# Groundhopper

A Java application that helps football fans track stadium visits, record matchday experiences, and explore their personal groundhopping history.

**[Watch the demo video](https://drive.google.com/file/d/1i6BLGzsyjkckXR0rTvknOs_4w1iOysif/view?usp=sharing)**

## The Problem

Football fans who enjoy visiting different stadiums often have no centralized way to organize their matchday experiences. Information about stadiums, matches, ratings, and personal memories can end up scattered across tickets, photos, notes, and spreadsheets. I built Groundhopper to bring all of this information together in one application while making it easier to track and analyze my groundhopping experiences.

## How It Works

Groundhopper keeps a personal database of football stadiums and the matches you attended at each one. Everything runs from a terminal menu, and your data is saved to CSV files after every change.

- Add, search, edit, and remove stadiums (name, city, country, home club, capacity).
- Record matches attended: date, teams, competition, final score.
- Rate each visit for atmosphere, stadium appearance, and overall experience (1-10), and add personal notes.
- Search, filter, and sort your visit history.
- View statistics: totals, average ratings, goals seen, most visited stadium, a stadium ranking, and achievements to unlock (such as visiting 5 stadiums or watching football in 3 countries).

![System diagram](docs/system-diagram.svg)

`Main` shows the menus and hands each choice to a manager class. `StadiumManager` and `VisitManager` own the data, `StatisticsManager` and `AchievementManager` read from both, and `FileManager` loads the CSV files at startup and saves them whenever something changes. Each visit points at a stadium by ID, so a stadium visited five times is stored once.

See the [System Design](docs/System-Diagram.md) and [Development Plan](docs/Development-Plan.md) for more detail.

## Tech Stack

- **Language:** Java 21
- **Libraries:** Java standard library only (`java.nio.file`, `java.time.LocalDate`, `java.util` collections). No third-party dependencies.
- **External tools:** JDK 21 (`javac` and `java`), Git, GitHub, Visual Studio Code
- **Data storage:** Two local CSV files, `data/stadiums.csv` and `data/visits.csv`

## Setup

You need Git and a JDK, version 21 or newer. Check with `java -version` and `javac -version`.

1. Clone the repository and move into it:

   ```bash
   git clone https://github.com/sheuc/groundhopper.git
   cd groundhopper
   ```

2. Compile the source into an `out` folder:

   ```bash
   javac -d out src/main/java/*.java
   ```

3. Run the app from the project folder (it stores data in `./data`):

   ```bash
   java -cp out Main
   ```

The first run creates `data/stadiums.csv` and `data/visits.csv` for you. These files are ignored by Git so personal visit history never gets committed.

## Usage

Pick a menu option by typing its number and pressing Enter. Invalid input is rejected and you are asked again. Press Enter at an edit prompt to keep the current value, and use `0` to go back or cancel.

Example session: adding a stadium, recording a visit, and viewing statistics (lines after a prompt are what the user typed):

```text
=================================
   GROUNDHOPPER
   Football stadium tracker
=================================
Loaded 0 stadium(s) and 0 visit(s).

--- Main Menu ---
1. Manage stadiums
2. Manage visits
3. View statistics
0. Exit
Choose an option: 1

--- Stadiums ---
Choose an option: 1

--- Add a Stadium ---
Stadium name: Old Trafford
City: Manchester
Country: England
Home club (optional): Manchester United
Capacity: 74310
Added Old Trafford (ID 1).
```

Then, from the Visits menu, option 1:

```text
--- Record a Visit ---
ID   Name          City        Country  Home Club            Capacity
1    Old Trafford  Manchester  England  Manchester United      74,310
Enter the ID of the stadium to record a visit for (0 to cancel): 1
Recording a visit to Old Trafford, Manchester.
Match date (yyyy-MM-dd): 2025-12-14
Home team: Manchester United
Away team: Liverpool
Competition: Premier League
Final score (home-away, for example 2-1): 2-1
Rate this visit from 1 (poor) to 10 (excellent).
Atmosphere rating (1-10): 9
Stadium appearance rating (1-10): 8
Overall experience rating (1-10): 9
Personal notes (optional): Loud from kick-off
Recorded visit 1: Manchester United vs Liverpool at Old Trafford.
```

And from Statistics, option 1 (Overview):

```text
--- Groundhopping Overview ---
Stadiums visited:                  1
Matches attended:                  1
Countries visited:                 1
Competitions seen:                 1
First match:                       2025-12-14
Latest match:                      2025-12-14

Average ratings (out of 10)
  Atmosphere:                      9.0
  Stadium appearance:              8.0
  Overall experience:              9.0

Highlights
  Best visit:                      Manchester United vs Liverpool at Old Trafford (2025-12-14), overall 9/10
  Most visited stadium:            none (each stadium visited once)
  Most seen team:                  none (each team seen once)
  Largest stadium visited:         Old Trafford (74,310)

Goals and results
  Goals seen:                      3 (3.0 per match)
  Home wins / draws / away wins:   1 / 0 / 0
```

## Running the Tests

The test suite uses only the Java standard library. From the project folder:

```bash
javac -d out src/main/java/*.java src/test/java/*.java
java -cp out TestRunner
```

The tests run in temporary folders, so they never change your own `data/` files.

## Roadmap

- [x] Set up the repository, README, Eisenhower Matrix, and system design
- [x] Create the `Stadium` and `Visit` classes
- [x] Build the terminal menu
- [x] Build stadium management (add, view, search, edit, remove, block duplicates)
- [x] Implement match visit tracking
- [x] Add ratings and personal notes
- [x] Implement CSV data storage
- [x] Add visit history, search, filtering, and sorting
- [x] Generate groundhopping statistics
- [x] Create stadium rankings
- [x] Develop a groundhopping achievement system
- [x] Add input validation, error handling, and automated tests
- [ ] Export statistics to a file
- [ ] Add a graphical interface

## Author

Chester Sheu

[GitHub Profile](https://github.com/sheuc)