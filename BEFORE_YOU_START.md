# Before You Start

This guide covers the prerequisites and setup required before running
the BookMyShow Movie Monitor.

## 1. Prerequisites

You need:

-   Windows, macOS, or Linux.
-   JDK 21.
-   Maven, or the Maven wrapper if the project includes it.
-   IntelliJ IDEA or another Java IDE (these instructions use IntelliJ
    IDEA).
-   An internet connection.
-   A Telegram account.
-   The project source code.

### Verify Java

Open a terminal and run:

``` bash
java -version
```

Confirm that Java 21 is installed.

### Verify Maven

Run:

``` bash
mvn -version
```

Confirm Maven is available and uses JDK 21. If the project contains
`mvnw.cmd` (Windows) or `mvnw` (macOS/Linux), you can use the wrapper
instead.

## 2. Open and build the project

1.  Open the project folder in IntelliJ IDEA.
2.  Allow IntelliJ to import the Maven project and download
    dependencies.
3.  Open **File → Project Structure → Project** and set the Project SDK
    to JDK 21.
4.  Reload the Maven project if dependencies have not been imported.
5.  From the project root, run:

``` bash
mvn clean compile
```

The project should compile successfully.

The Playwright Java dependency should already be declared in `pom.xml`.
If it is missing, add this dependency (the project version described in
this guide is 1.64.0):

``` xml
<dependency>
    <groupId>com.microsoft.playwright</groupId>
    <artifactId>playwright</artifactId>
    <version>1.64.0</version>
</dependency>
```

Do not add a duplicate if it is already present.

## 3. Install Playwright Chromium

The Playwright Java library and its browser binary are separate. Install
the Chromium build compatible with the Playwright dependency.

From the project root, run:

``` bash
mvn exec:java -Dexec.mainClass=com.microsoft.playwright.CLI -Dexec.args="install chromium"
```

If Maven cannot resolve the `exec` plugin prefix, use:

``` bash
mvn org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=com.microsoft.playwright.CLI -Dexec.args="install chromium"
```

Wait for the download and installation to finish. You do not normally
need to install Google Chrome separately; Playwright downloads its own
compatible Chromium build.

On Linux, if Playwright reports missing system libraries, install the
operating-system dependencies it identifies. Use the appropriate
permissions for your distribution.

## 4. Create a Telegram bot

The application sends notifications through a Telegram bot. You need a
bot token and your Telegram chat ID.

### Create the bot

1.  Open Telegram and search for **@BotFather**.
2.  Open the verified BotFather account.
3.  Send `/newbot`.
4.  Follow the prompts to choose a display name and username. The
    username must end in `bot`.
5.  BotFather will provide an API token. It looks similar to:

``` text
123456789:ABC...secret-token...
```

6.  Copy the token and keep it private. Anyone with the token may be
    able to control your bot.

### Start a conversation with the bot

1.  Open your newly created bot using its username.
2.  Press **Start**, or send it a message such as `Hello`.

A bot generally cannot initiate a private conversation until you have
started it.

### Obtain your chat ID

After messaging your bot, open this URL in a browser, replacing
`YOUR_BOT_TOKEN` with your actual token:

``` text
https://api.telegram.org/botYOUR_BOT_TOKEN/getUpdates
```

Find the `chat` object for the message you sent. Its `id` is your chat
ID. For a private conversation, it is usually numeric.

Example response fragment:

``` json
{
  "message": {
    "chat": {
      "id": 123456789,
      "type": "private"
    }
  }
}
```

Use `chat.id`, not the message ID.

Never publish your bot token or commit it to source control.

## 5. Configure environment variables

The application reads these environment variables:

  Variable               Value
  ---------------------- -----------------------------
  `TELEGRAM_BOT_TOKEN`   Token provided by BotFather
  `TELEGRAM_CHAT_ID`     Your Telegram chat ID

### IntelliJ IDEA

1.  Open **Run → Edit Configurations**.
2.  Select the Application configuration for `PlaywrightTest`. Create
    one if needed.
3.  Set the main class to:

``` text
org.example.PlaywrightTest
```

4.  Find **Environment variables** and add both variables:

``` text
TELEGRAM_BOT_TOKEN=your_actual_bot_token;TELEGRAM_CHAT_ID=your_actual_chat_id
```

Replace the example values with your real values. Save the run
configuration.

### Windows PowerShell alternative

You can set the variables in a PowerShell session before launching the
application:

``` powershell
$env:TELEGRAM_BOT_TOKEN="your_actual_bot_token"
$env:TELEGRAM_CHAT_ID="your_actual_chat_id"
```

These values apply to that PowerShell session and processes launched
from it.

## 6. Verify Telegram setup

`TelegramService` reads the environment variables when it is
constructed. If either variable is missing, it throws an error naming
the missing variable.

Once Telegram delivery has been verified, remove any temporary
test-message call from the normal monitoring flow. The application
should send notifications only for the configured movie-found and
access-denied scenarios.

## 7. Run the monitor

1.  Confirm Chromium installation completed.
2.  Confirm both Telegram environment variables are configured.
3.  Open `PlaywrightTest.java` in IntelliJ.
4.  Run its `main` method using the green Run icon.

Watch the IntelliJ Run console. The application logs each cycle, opens
the cinema page, checks the target dates in sequence, closes Chromium,
and waits five minutes before the next cycle.

## 8. Keep it running

-   Keep the computer powered on and connected to the internet.
-   Disable sleep and hibernation for the monitoring period.
-   The display may be turned off, but the computer must not sleep.
-   Keep the IntelliJ run process active. Stopping it or closing the
    application stops monitoring.

## 9. Troubleshooting

### `TELEGRAM_BOT_TOKEN environment variable is missing`

Check that the run configuration contains the exact variable name
`TELEGRAM_BOT_TOKEN`.

### `TELEGRAM_CHAT_ID environment variable is missing`

Check that `TELEGRAM_CHAT_ID` is configured and contains the `chat.id`
value from the Telegram `getUpdates` response.

### Telegram messages are not arriving

-   Confirm you pressed **Start** or sent a message to the bot.
-   Verify the chat ID and bot token.
-   Check the IntelliJ console for the Telegram API response printed by
    `TelegramService`.
-   If the token was exposed publicly, revoke it through BotFather and
    configure the replacement token.

### Playwright says the browser executable is missing

Run the Chromium installation command from section 3 again. Run it under
the same operating-system user account that will run the application.

### BookMyShow shows an access-denied page

The application sends an alert and stops when it recognises one of the
configured access-block messages. Check BookMyShow manually. The
application does not attempt to bypass the block.

### The target date is not selectable

The application treats an unavailable date as not yet selectable and
retries after five minutes. Per the configured sequence, it does not
check December 18 until December 17 is selectable and has been checked.

------------------------------------------------------------------------

When setup is complete, see [README.md](README.md) for the project
overview and monitoring behaviour.
