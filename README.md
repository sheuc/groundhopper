# Groundhopper

A Java application that helps football fans track stadium visits, record matchday experiences, and explore their personal groundhopping history.

## The Problem

Football fans who enjoy visiting different stadiums often have no centralized way to organize their matchday experiences. Information about stadiums, matches, ratings, and personal memories can end up scattered across tickets, photos, notes, and spreadsheets. I built Groundhopper to bring all of this information together in one application while making it easier to track and analyze my groundhopping experiences.

## How It Works

Groundhopper allows users to build a personal database of football stadiums and record matches they attend at each location.

- Add and manage football stadiums with information such as name, city, country, and home club.
- Record matches attended, including date, teams, competition, and final score.
- Rate stadium atmosphere, appearance, and overall experience.
- Add personal notes about each visit.
- View and filter previous stadium visits.
- Generate statistics about stadiums visited, matches attended, and personal ratings.

The application will store information locally using CSV files, allowing users to keep their groundhopping history between sessions.

See the [System Design](docs/System-Diagram.md) and [Development Plan](docs/Development-Plan.md) for more detail.

## Tech Stack

- **Language:** Java 21
- **Libraries:** Java standard library (ArrayList, HashMap, LocalDate, File I/O, etc.)
- **External tools:** Git, GitHub, Visual Studio Code
- **Data Storage:** CSV files

## Setup

The application is currently in development. Setup instructions will be added once the initial version is complete.

```bash
git clone https://github.com/sheuc/groundhopper.git
cd groundhopper
```

## Usage

Groundhopper will run through a terminal-based menu where users can manage stadiums, record visits, and view statistics.

Usage instructions and examples will be added once the application is functional.

## Running the Tests

The test suite uses only the Java standard library. From the project folder:

```bash
javac -d out src/main/java/*.java src/test/java/*.java
java -cp out TestRunner
```

The tests run in temporary folders, so they never change your own `data/` files.

## Roadmap

- Build stadium management system
- Implement match visit tracking
- Add ratings and personal notes
- Implement CSV data storage
- Add visit history and filtering
- Generate groundhopping statistics
- Create stadium rankings

## Author

Chester Sheu

[GitHub Profile](https://github.com/sheuc)