# Groundhopper: Development Plan

## 1. Project Overview

Groundhopper is a Java application designed to help football fans organize and analyze their stadium visits and matchday experiences.

Users can maintain a personal database of football stadiums, record matches they attend, rate their experiences, and view statistics about their groundhopping history.

The goal is to create a functional, organized, and polished application that demonstrates Java programming skills and can be presented in a portfolio or on a resume.

## 2. Project Goals

The completed application should allow users to:

- Add, view, search, edit, and remove stadiums.
- Record football matches attended at specific stadiums.
- Rate stadium atmosphere, appearance, and overall experience.
- Add personal notes to individual visits.
- View their complete visit history.
- Search, sort, and filter recorded visits.
- Calculate statistics about their groundhopping history.
- Rank stadiums based on personal ratings.
- Save information between application sessions.

## 3. Project Constraints

The following constraints define the scope of the initial version.

### Technical Constraints

- Programming language: Java 21.
- Development environment: Visual Studio Code.
- Version control: Git and GitHub.
- Data storage: Local CSV files.
- User interface: Terminal-based menu.
- Dependencies: Prefer the Java standard library.
- No external database is required.
- No external API is required for the initial version.

### Scope Constraints

The project should prioritize a functional application over a large number of features.

The initial version will not include:

- User accounts or authentication.
- Cloud synchronization.
- Social features or shared profiles.
- Live football scores.
- Automatic collection of stadium or match information.
- Interactive maps.
- Photo uploads.
- A graphical user interface.

These features can be considered for future versions, but they should not delay completion of the core application.

### Development Constraints

- Keep the code organized into separate classes.
- Avoid putting the entire application inside Main.java.
- Use meaningful variable and method names.
- Validate user input before saving information.
- Handle invalid input and missing files without crashing.
- Keep stadium and visit information organized separately.
- Use unique IDs to connect visits to stadiums.
- Commit meaningful progress to GitHub throughout development.
- Keep documentation updated as the application changes.

## 4. Application Structure

The planned project structure is:

```
Groundhopper/
    src/
        main/
            java/
                Main.java
                Stadium.java
                Visit.java
                StadiumManager.java
                VisitManager.java
                StatisticsManager.java
                FileManager.java
                InputHelper.java
        test/
            java/
                TestRunner.java
    data/
        stadiums.csv
        visits.csv
    docs/
        Eisenhower-Matrix.md
        System-Diagram.md
        Development-Plan.md
    README.md
    .gitignore
```

Additional classes can be created if they improve organization, but unnecessary complexity should be avoided.

## 5. Core Classes

### Stadium.java

Represents a football stadium.

Information:
- Stadium ID
- Name
- City
- Country
- Home club
- Capacity

Responsibilities:
- Store stadium information.
- Provide getters and setters.
- Maintain a unique stadium ID.

### Visit.java

Represents a match attended at a stadium.

Information:
- Visit ID
- Stadium ID
- Match date
- Home team
- Away team
- Competition
- Final score
- Atmosphere rating
- Stadium appearance rating
- Overall rating
- Personal notes

Responsibilities:
- Store matchday information.
- Provide getters for visit information.
- Connect each visit to an existing stadium.

### StadiumManager.java

Responsibilities:
- Add stadiums.
- Display all stadiums.
- Search for stadiums.
- Edit stadium information.
- Remove stadiums when appropriate.
- Prevent duplicate stadium entries.

### VisitManager.java

Responsibilities:
- Record new visits.
- Display visit history.
- Search and filter visits.
- Edit existing visits.
- Remove visits.
- Verify that a selected stadium exists.

### StatisticsManager.java

Responsibilities:
- Calculate total stadiums visited.
- Calculate total matches attended.
- Calculate average atmosphere rating.
- Calculate average stadium appearance rating.
- Calculate average overall experience rating.
- Identify the highest-rated stadiums.
- Provide additional useful statistics.

### FileManager.java

Responsibilities:
- Load stadium information from CSV.
- Load visit information from CSV.
- Save stadium information to CSV.
- Save visit information to CSV.
- Handle missing or empty files.
- Preserve information between application sessions.

### Main.java

Responsibilities:
- Start the application.
- Display the main menu.
- Collect user input.
- Direct users to the appropriate manager.
- Allow users to exit the application safely.

## 6. Development Milestones

Each milestone should represent a meaningful improvement and should generally receive its own Git commit.

### Milestone 1: Project Setup

- [x] Create GitHub repository.
- [x] Initialize local Git repository.
- [x] Connect local project to GitHub.
- [x] Create initial project folders.
- [x] Create README.
- [x] Create Eisenhower Matrix.
- [x] Create System Design documentation.
- [x] Create .gitignore.
- [x] Upload initial project documentation.

### Milestone 2: Core Data Classes

- [x] Create Stadium.java.
- [x] Add stadium fields and constructor.
- [x] Add stadium getters and setters.
- [x] Create Visit.java.
- [x] Add visit fields and constructor.
- [x] Add visit getters.
- [x] Test object creation.

### Milestone 3: Main Application

- [x] Create Main.java.
- [x] Create terminal-based main menu.
- [x] Add options for stadium management.
- [x] Add options for visit management.
- [x] Add statistics option.
- [x] Add exit option.
- [x] Handle invalid menu selections.

### Milestone 4: Stadium Management

- [x] Create StadiumManager.java.
- [x] Add new stadiums.
- [x] Display all stadiums.
- [x] Search for a stadium.
- [x] Edit stadium information.
- [x] Remove stadiums.
- [x] Prevent duplicate stadium entries.

### Milestone 5: Match Visit Tracking

- [x] Create VisitManager.java.
- [x] Record a match visit.
- [x] Select an existing stadium.
- [x] Enter match information.
- [x] Add atmosphere and stadium ratings.
- [x] Add overall experience rating.
- [x] Add optional personal notes.
- [x] Display recorded visits.

### Milestone 6: Data Storage

- [x] Create FileManager.java.
- [x] Create stadiums.csv.
- [x] Create visits.csv.
- [x] Save stadium information.
- [x] Save visit information.
- [x] Load information when the application starts.
- [x] Handle missing or empty files.
- [x] Verify that information persists after restarting.

### Milestone 7: Visit History

- [x] Display complete visit history.
- [x] Search visits by team or stadium.
- [x] Filter visits by country.
- [x] Filter visits by competition.
- [x] Sort visits by date.
- [x] Allow users to edit and remove visits.

### Milestone 8: Statistics and Rankings

- [x] Create StatisticsManager.java.
- [x] Calculate total stadiums visited.
- [x] Calculate total matches attended.
- [x] Calculate average ratings.
- [x] Display highest-rated stadiums.
- [x] Display useful groundhopping statistics.

### Milestone 9: Validation and Testing

- [x] Validate required stadium information.
- [x] Validate dates.
- [x] Validate rating values between 1 and 10.
- [x] Prevent visits from referencing nonexistent stadiums.
- [x] Handle invalid menu input.
- [x] Test empty data files.
- [x] Test duplicate entries.
- [x] Test saving and loading.
- [x] Test editing and deleting records.
- [x] Fix identified bugs.

### Milestone 10: Final Polish

- [ ] Improve terminal menu formatting.
- [ ] Make error messages understandable.
- [ ] Improve code organization.
- [ ] Remove unnecessary code.
- [ ] Update README setup instructions.
- [ ] Add usage examples.
- [ ] Finalize system documentation.
- [ ] Test the application from a fresh GitHub clone.
- [ ] Make final GitHub commit.

## 7. Data Validation Requirements

The application should enforce the following rules:

- Stadium names cannot be empty.
- City and country cannot be empty.
- Stadium capacity must be a valid nonnegative number.
- Stadium IDs must be unique.
- Visit IDs must be unique.
- Every visit must reference an existing stadium.
- Match dates must be valid dates.
- Atmosphere ratings must be between 1 and 10.
- Stadium appearance ratings must be between 1 and 10.
- Overall experience ratings must be between 1 and 10.
- Required match information cannot be empty.
- Optional notes can be left blank.

## 8. Data Storage Requirements

The application will use two separate CSV files.

### stadiums.csv

Stores:
- Stadium ID
- Name
- City
- Country
- Home club
- Capacity

### visits.csv

Stores:
- Visit ID
- Stadium ID
- Match date
- Home team
- Away team
- Competition
- Score
- Atmosphere rating
- Stadium rating
- Overall rating
- Notes

The application must load existing records when it starts and save changes so that data is not lost when it closes.

CSV handling should account for commas and quotation marks in user-entered text.

## 9. GitHub Workflow

Every meaningful development milestone should be committed to GitHub.

Suggested commit messages:

1. Initial project setup and documentation
2. Create stadium and visit classes
3. Implement main terminal menu
4. Add stadium management
5. Add match visit tracking
6. Implement CSV data storage
7. Add visit history and filtering
8. Implement groundhopping statistics
9. Add validation and error handling
10. Finalize application and documentation

Before finishing a development session:

- Save all files.
- Check that the application compiles.
- Test any new functionality.
- Stage changes using `git add .`
- Commit changes with a descriptive message.
- Push changes to GitHub.

## 10. Definition of Completion

Groundhopper is considered complete when:

- Users can create and manage stadium records.
- Users can record matches attended at existing stadiums.
- Users can rate and describe their experiences.
- Users can view and search their visit history.
- Users can access useful statistics.
- Information is saved and loaded correctly.
- Invalid input is handled appropriately.
- The application can be run from a fresh clone.
- The README contains accurate setup and usage instructions.
- The GitHub repository contains the completed source code and documentation.

## 11. Future Improvements

These features are outside the initial completion requirements but could be added later:

- Stadium wishlist.
- Groundhopping passport.
- Country and competition milestones.
- More detailed stadium rankings.
- Graphical user interface.
- Interactive map of visited stadiums.
- External football data integration.
- Exporting groundhopping statistics.

The priority is to finish a reliable and well-organized terminal application before attempting these improvements.
