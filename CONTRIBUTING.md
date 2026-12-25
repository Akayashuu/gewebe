# Contributing

Thank you for helping. Bug reports with a small page that shows the problem are the most useful thing you can send.

## Set up

Java 25 and [Bun](https://bun.sh) 1.5 are needed. Gradle downloads the rest.

```sh
./gradlew spotlessApply
./gradlew check assemble
```

To see a page without the game:

```sh
./gradlew :preview:installDist
preview/build/install/preview/bin/preview page.html page.png
```

## Rules the build checks

- `spotlessApply` formats the code.
- Warnings of the compiler, Error Prone, NullAway and Checkstyle stop the build.
- Public types and methods have one line of Javadoc. There is no other comment: a name says what the code does.
- `core` depends on nothing.

## Pull requests

- One subject for each pull request.
- A change of behaviour comes with a test that fails without it.
- When a page now looks different, add an image from before and after.
- Update `docs/` when you add or remove something a page can use, and add a line to `CHANGELOG.md`.
