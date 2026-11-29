# BookMyShow Movie Monitor

A Java application that monitors a specific BookMyShow cinema page for
**Avengers: Doomsday** on **December 17 and 18, 2026**. It uses
Playwright to read the rendered cinema page and sends Telegram
notifications when the movie is listed or when BookMyShow blocks access.

## Monitoring configuration

  Setting            Value
  ------------------ -----------------------------------------------
  Movie              Avengers: Doomsday
  City               Bengaluru
  Cinema             Swagath ShankarNag (ONYX) LED Cinema, MG Road
  Cinema code        `SSNR`
  Dates              December 17 and 18, 2026
  Polling interval   5 minutes
  Notifications      Telegram
  Database           None

## How it works

1.  Launches a fresh Chromium browser.
2.  Opens the BookMyShow page for the target cinema.
3.  Looks for December 17 in the date selector.
    -   If December 17 is not selectable, December 18 is not checked.
        The browser closes and the application retries after five
        minutes.
4.  If December 17 is selectable, selects it and searches the rendered
    page text for `Avengers: Doomsday`.
    -   If found, sends a Telegram notification and stops.
    -   If not found, proceeds to December 18.
5.  Checks December 18 in the same way.
    -   If found, sends a Telegram notification and stops.
    -   If not found, closes the browser and retries after five minutes.
6.  If BookMyShow displays a recognised access-denied/blocked message,
    sends a Telegram alert and stops.

The monitor detects movie listings only. It does **not** check seat
availability, ticket prices, or whether booking is possible.

## Telegram notifications

### Movie found

The message includes the movie title, cinema name, detected date, and a
BookMyShow cinema page link. The detected date is populated dynamically.

Example:

``` text
🎬 AVENGERS: DOOMSDAY IS NOW LISTED!

📍 Cinema: Swagath ShankarNag (ONYX) LED Cinema, MG Road, Bengaluru
📅 Date: December 17, 2026

Check showtimes and book your tickets:
[BookMyShow cinema page]
```

### Access denied

If the page contains a recognised block message, Telegram receives an
alert with the cinema, detection timestamp, and a note that monitoring
has stopped.

### Other errors

Unexpected errors such as network errors or navigation timeouts are
printed to the console. The application currently retries after five
minutes; these errors do not send Telegram notifications.

## Technology

-   Java 21
-   Maven
-   Spring Boot project (the monitor is currently launched directly from
    `PlaywrightTest.main()`)
-   Playwright for Java
-   Chromium
-   Telegram Bot API
-   Java `HttpClient`

## Project structure

The relevant source files are expected under
`src/main/java/org/example/`:

``` text
src/main/java/org/example/
├── BmsMovieMonitorApplication.java
├── PlaywrightTest.java
└── TelegramService.java
```

-   `PlaywrightTest.java` contains the monitoring loop and Playwright
    logic.
-   `TelegramService.java` sends Telegram messages.
-   `BmsMovieMonitorApplication.java` is the Spring Boot entry point.
    The current monitor is run directly from `PlaywrightTest`, not
    through Spring Boot scheduling.

## Setup and running

See [BEFORE_YOU_START.md](BEFORE_YOU_START.md) for prerequisites and
step-by-step setup, including Java, Maven, Chromium installation,
Telegram bot creation, and environment variables.

In brief:

1.  Complete the setup in `BEFORE_YOU_START.md`.
2.  Open the project in IntelliJ IDEA.
3.  Configure `TELEGRAM_BOT_TOKEN` and `TELEGRAM_CHAT_ID` in the run
    configuration.
4.  Open `PlaywrightTest.java` and run its `main` method.

The application launches a visible Chromium window for each cycle,
closes it after the check, and waits five minutes before the next cycle.

## Operational notes

-   The computer must remain powered on and connected to the internet.
-   Prevent sleep and hibernation while monitoring. The display can be
    off, but the computer must stay awake.
-   Keep the Telegram bot token private. Do not commit it to source
    control.
-   The monitor is stateless; it does not preserve cycle state in a
    database.
-   BookMyShow page layout or selectors may change and require code
    updates.
-   If BookMyShow blocks access, the application reports the recognised
    block page and stops. It does not attempt to bypass access controls.
-   The polling interval is controlled by `CHECK_INTERVAL_MS` in
    `PlaywrightTest.java`.
