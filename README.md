# Database Engine - Milestones 1 & 2

[![Java](https://img.shields.io/badge/Java-8%2B-orange.svg)](https://www.oracle.com/java/)
[![Maven](https://img.shields.io/badge/Maven-3.6%2B-red.svg)](https://maven.apache.org/)
[![JUnit](https://img.shields.io/badge/JUnit-4.13.2-green.svg)](https://junit.org/junit4/)

This repository contains a compact Java database engine developed across two database course milestones. It implements table creation, fixed-size data pages, serialized persistent storage, record selection, bitmap indexing, missing-page validation, and page recovery.

The implementation is intentionally educational: data is stored in Java serialized `.db` files instead of using an external database server. This makes the storage layout, page organization, index behavior, traces, and recovery process easy to inspect.

---

## Table of Contents

- [Features](#features)
- [Milestone Progression](#milestone-progression)
- [Architecture](#architecture)
- [Storage Model](#storage-model)
- [Bitmap Indexing](#bitmap-indexing)
- [Missing-Page Recovery](#missing-page-recovery)
- [Repository Structure](#repository-structure)
- [Getting Started](#getting-started)
- [Running the Demo](#running-the-demo)
- [Public API](#public-api)
- [Trace Information](#trace-information)
- [Testing](#testing)
- [Known Limitations](#known-limitations)

---

## Features

- Create tables with user-defined column names
- Insert string-based records
- Organize records into fixed-size pages
- Persist tables, pages, and indexes as Java objects
- Select all records
- Select a record by page and record position
- Select records using equality conditions
- Combine multiple conditions during selection
- Create bitmap indexes for table columns
- Select records using one or several bitmap indexes
- Detect records stored in missing pages
- Reconstruct deleted pages from retained table data
- Measure operation execution time and maintain operation traces

---

## Milestone Progression

### Milestone 1: Page-Based Database Engine

Milestone 1 introduces the core database engine:

- `DBApp` is the public entry point
- `Table` stores schema information, records, page metadata, and traces
- `Page` stores a fixed number of records
- `FileManager` serializes and loads database objects from disk
- Tables are queried with full scans or equality conditions

### Milestone 2: Indexing and Recovery

Milestone 2 builds on the Milestone 1 storage model:

- `BitmapIndex` stores one bit vector for each distinct indexed value
- `DBApp.createBitMapIndex(...)` creates an index for a column
- `DBApp.selectIndex(...)` uses indexes for faster filtering
- Bitmap and non-bitmap conditions can be combined
- `validateRecords(...)` identifies records whose pages are missing
- `recoverRecords(...)` recreates missing pages

The combined source tree uses the Milestone 2 implementation as its base because it includes the page engine and adds bitmap indexing and recovery.

---

## Architecture

```text
DBApp
  ├── public table and selection operations
  ├── bitmap-index creation and lookup
  └── missing-page validation and recovery

Table
  ├── table name
  ├── column names
  ├── in-memory record collection
  ├── page count and record count
  ├── indexed-column metadata
  └── operation trace

Page
  └── fixed-size collection of records

BitmapIndex
  ├── distinct value-to-bitmap mapping
  └── bitmap list

FileManager
  └── serialization and file-system persistence
```

### Main classes

| Class | Responsibility |
|---|---|
| `DBApp` | Public database operations and Milestone 2 features |
| `Table` | Table metadata, records, page state, and traces |
| `Page` | Fixed-size storage unit for a contiguous record subset |
| `BitmapIndex` | Value-to-bit-vector index representation |
| `FileManager` | Reads and writes tables, pages, and indexes |

---

## Storage Model

The engine stores all values as `String[]` arrays. A table is represented by an object in a directory named after the table:

```text
Tables/
  student/
    student.db
    0.db
    1.db
    2.db
```

- `student.db` contains serialized `Table` metadata and records.
- `0.db`, `1.db`, and subsequent files contain serialized `Page` objects.
- Index files use the column name as the filename, such as `gpa.db`.

`DBApp.dataPageSize` controls the number of records per page. Its default is `2`. Page numbering is based on record position:

```text
record index = 0, 1  -> page 0
record index = 2, 3  -> page 1
record index = 4, 5  -> page 2
```

Object serialization is handled with `ObjectOutputStream` and `ObjectInputStream`. The engine uses the location of `FileManager.class` to determine the database directory.

---

## Bitmap Indexing

A bitmap index creates a bit vector for every distinct value in a column. Each bit position corresponds to a record position in the table.

For a column with values:

```text
["CS", "BI", "CS", "CS", "BI"]
```

the indexes would be represented logically as:

```text
CS: 10110
BI: 01001
```

A `1` means that the record at that position has the associated value.

The engine supports:

- Fully indexed condition selection
- No-index condition selection
- Selection where only some conditions use indexes
- Combining indexed conditions with regular column conditions

`createBitMapIndex(tableName, columnName)` rebuilds the bitmap mapping from the table's current records. The index is recreated when records are inserted.

---

## Missing-Page Recovery

The recovery mechanism assumes that the table object retains the original records even if a page file has been deleted.

### Validation

`validateRecords(tableName)`:

1. Iterates through every expected page number
2. Attempts to load each page
3. Records the table rows belonging to missing page files
4. Adds a validation entry to the table trace

### Recovery

`recoverRecords(tableName, missingRecords)`:

1. Identifies the missing page numbers
2. Divides missing records into page-size groups
3. Creates new `Page` objects
4. Rewrites those pages to disk
5. Adds a recovery entry to the table trace

After recovery, `validateRecords(...)` should return an empty list.

---

## Repository Structure

```text
java-database-engine/
├── pom.xml
├── README.md
├── .gitignore
└── src/
    ├── main/java/DBMS/
    │   ├── DBApp.java
    │   ├── Table.java
    │   ├── Page.java
    │   ├── FileManager.java
    │   └── BitmapIndex.java
    └── test/java/DBMS/
        ├── DBAppTests.java
        ├── DBAppTestsMS2.java
        └── Milestone 1/2 test suites
```

---

## Getting Started

### Requirements

- JDK 8 or newer
- Apache Maven 3.6 or newer
- A terminal with access to Java and Maven

Verify the installed tools:

```bash
java -version
javac -version
mvn -version
```

### Build

If Maven is installed:

```bash
mvn clean test
```

Compile and package without running tests:

```bash
mvn clean package -DskipTests
```

The repository can also be compiled directly with `javac`:

```bash
javac -encoding UTF-8 -d target/classes src/main/java/DBMS/*.java
```

---

## Running the Demo

The included `DBApp.main(...)` demonstrates table creation, insertion, deletion, validation, recovery, and tracing.

With Maven:

```bash
mvn -q compile exec:java -Dexec.mainClass=DBMS.DBApp
```

Without Maven:

```bash
javac -encoding UTF-8 -d target/classes src/main/java/DBMS/*.java
java -cp target/classes DBMS.DBApp
```

The demo creates a `student` table with:

- `id`
- `name`
- `major`
- `semester`
- `gpa`

It then deletes two pages and recovers the missing records from the table object's retained data.

---

## Public API

All primary operations are exposed through static methods in `DBApp`.

### Create a table

```java
String[] columns = {"id", "name", "major", "semester", "gpa"};
DBApp.createTable("student", columns);
```

### Insert a record

```java
String[] record = {"1", "Ali", "CS", "5", "3.5"};
DBApp.insert("student", record);
```

The record values must correspond positionally with the table columns.

### Select all records

```java
ArrayList<String[]> records = DBApp.select("student");
```

### Select by page and record position

```java
ArrayList<String[]> records =
        DBApp.select("student", pageNumber, recordNumber);
```

### Select using equality conditions

```java
String[] columns = {"major", "semester"};
String[] values = {"CS", "5"};

ArrayList<String[]> records =
        DBApp.select("student", columns, values);
```

Conditions are combined using AND semantics.

### Create a bitmap index

```java
DBApp.createBitMapIndex("student", "major");
```

### Select using bitmap indexes

```java
String[] columns = {"major", "semester"};
String[] values = {"CS", "5"};

ArrayList<String[]> records =
        DBApp.selectIndex("student", columns, values);
```

### Validate and recover pages

```java
ArrayList<String[]> missing =
        DBApp.validateRecords("student");

DBApp.recoverRecords("student", missing);
```

### Read operation traces

```java
String fullTrace = DBApp.getFullTrace("student");
String lastTrace = DBApp.getLastTrace("student");
```

---

## Trace Information

The engine records operations such as:

- Table creation
- Record insertion
- Full-table selection
- Pointer-based selection
- Conditional selection
- Bitmap-index creation
- Bitmap selection
- Missing-record validation
- Page recovery

Example format:

```text
Inserted:[1, Ali, CS, 5, 3.5], at page number:0, execution time (mil):3
Validating records 2 records missing.
Recovering 2 records in pages: [1]
Pages Count: 3, Records Count: 5
```

Execution time is measured in milliseconds and should not be treated as a formal benchmark. It is primarily useful for display and trace validation.

---

## Testing

The project includes Milestone 1 and Milestone 2 JUnit test suites.

Tests cover, among other things:

- Folder and table creation
- Page assignment
- Record insertion
- Full-table and pointer selection
- Equality-condition selection
- Execution traces
- Bitmap-index creation
- Fully indexed selections
- Mixed indexed/non-indexed selections
- Missing-page validation
- Page recovery

The tests require JUnit 4 and Hamcrest. The Maven configuration includes JUnit 4.13.2 and Surefire support.

Run all tests with Maven:

```bash
mvn clean test
```

---

## Known Limitations

- Records must be `String[]` values
- Equality selection is supported; range operators are not implemented
- Bitmap values are reconstructed in Java memory
- Storage uses Java object serialization rather than SQL or a database server
- Indexes are not automatically updated across every possible operation
- The file layout depends on the location of `FileManager.class`
- Deleted page recovery relies on the table's retained record collection
- Trace timings are environment-dependent

These limitations are consistent with the scope of an educational database-engine assignment.

---

