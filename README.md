# orbital-shelter
30일의 궤도 - 26-2학기 JAVA 실습 - 개인 프로젝트

## Project structure

- `src/`: Java source files
- `bin/`: compiled class files (generated automatically)
- `data/events.csv`: initial astronomical event data (CSV header only)
- `resources/images/`: image resources for future Swing UI work

Run commands from the project root.

## Build and run

```powershell
New-Item -ItemType Directory -Force bin
javac -encoding UTF-8 -d bin src\*.java
java -cp bin App
```

In VS Code, the Java project is configured to compile sources from `src/` into
`bin/`. UTF-8 is used for source files.

## Test record

- Build and run: `javac -encoding UTF-8 -d bin src\*.java` followed by
  `java -cp bin App` — passed; output: `Hello, World!`
