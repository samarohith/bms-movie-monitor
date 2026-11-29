package org.example;

import com.microsoft.playwright.*;
import com.microsoft.playwright.options.WaitUntilState;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.regex.Pattern;

public class PlaywrightTest {

    private static final ZoneId INDIA_ZONE =
            ZoneId.of("Asia/Kolkata");

    private static final String CINEMA_NAME =
            "Swagath ShankarNag (ONYX) LED Cinema, MG Road, Bengaluru";

    private static final String CINEMA_BASE_URL =
            "https://in.bookmyshow.com/cinemas/bengaluru/"
                    + "swagath-shankarnag-onyx-led-cinema-mg-road/"
                    + "buytickets/SSNR/";

    private static final String BOOKING_URL =
            CINEMA_BASE_URL + "20261217";

    private static final Pattern MOVIE_PATTERN =
            Pattern.compile(
                    "Avengers\\s*:\\s*Doomsday",
                    Pattern.CASE_INSENSITIVE
            );

    private static final long CHECK_INTERVAL_MS = 5 * 60 * 1000;

    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");

    private static final DateTimeFormatter URL_DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd");

    enum CheckResult {
        DATE_NOT_AVAILABLE,
        MOVIE_FOUND,
        MOVIE_NOT_FOUND,
        ACCESS_BLOCKED
    }

    public static void main(String[] args) throws InterruptedException {

        int cycle = 1;

        TelegramService telegramService = new TelegramService();

        try (Playwright playwright = Playwright.create()) {

            while (true) {

                System.out.println("\n==================================");
                System.out.println("Starting check cycle: " + cycle);
                System.out.println("==================================");

                Browser browser = null;

                boolean movieFound = false;
                boolean accessBlocked = false;

                String foundDate = null;

                try {

                    // Launch a fresh browser for this cycle.
                    browser = playwright.chromium().launch(
                            new BrowserType.LaunchOptions()
                                    .setHeadless(false)
                    );

                    Page page = browser.newPage();

                    // Generate the cinema URL using today's date in IST.
                    String cinemaUrl = getCinemaUrl();

                    System.out.println("Opening Swagath ShankarNag...");
                    System.out.println("Starting URL: " + cinemaUrl);

                    page.navigate(cinemaUrl, new Page.NavigateOptions()
                            .setWaitUntil(WaitUntilState.DOMCONTENTLOADED)
                            .setTimeout(60000));

                    page.waitForTimeout(5000);

                    System.out.println("Page loaded: " + page.url());

                    if (isAccessBlocked(page)) {

                        System.out.println("\nACCESS_BLOCKED");

                        accessBlocked = true;

                    } else {

                        // Check December 17 first.
                        CheckResult dec17 = checkDate(page, "17", "Dec");

                        if (dec17 == CheckResult.ACCESS_BLOCKED) {

                            accessBlocked = true;

                        } else if (dec17 == CheckResult.DATE_NOT_AVAILABLE) {

                            System.out.println(
                                    "December 17 is not available yet."
                            );

                            System.out.println(
                                    "December 18 will not be checked."
                            );

                        } else if (dec17 == CheckResult.MOVIE_FOUND) {

                            movieFound = true;
                            foundDate = "December 17, 2026";

                        } else {

                            System.out.println(
                                    "\nMovie not found on December 17."
                            );

                            System.out.println("Checking December 18...");

                            CheckResult dec18 = checkDate(page, "18", "Dec");

                            if (dec18 == CheckResult.ACCESS_BLOCKED) {

                                accessBlocked = true;

                            } else if (dec18 == CheckResult.MOVIE_FOUND) {

                                movieFound = true;
                                foundDate = "December 18, 2026";

                            } else if (dec18 == CheckResult.DATE_NOT_AVAILABLE) {

                                System.out.println(
                                        "December 18 is not available yet."
                                );

                            } else {

                                System.out.println(
                                        "Movie not found on December 18."
                                );
                            }
                        }
                    }

                } catch (Exception e) {

                    System.out.println(
                            "Error during check: " + e.getMessage()
                    );

                    e.printStackTrace();

                } finally {

                    // Close Chromium after every cycle.
                    if (browser != null && browser.isConnected()) {

                        browser.close();

                        System.out.println("\nBrowser closed.");
                    }
                }

                // Print completion timestamp.
                String timestamp = LocalDateTime.now(INDIA_ZONE)
                        .format(TIMESTAMP_FORMAT);

                System.out.println(
                        "\nLast check completed at: " + timestamp
                );

                // Send Telegram notification if movie is found.
                if (movieFound) {

                    System.out.println("\nAVENGERS: DOOMSDAY FOUND!");

                    String message =
                            "🎬 AVENGERS: DOOMSDAY IS NOW LISTED!\n\n"
                                    + "📍 Cinema: " + CINEMA_NAME + "\n"
                                    + "📅 Date: " + foundDate + "\n\n"
                                    + "Check showtimes and book your tickets:\n"
                                    + BOOKING_URL;

                    boolean notificationSent =
                            telegramService.sendMessage(message);

                    if (notificationSent) {

                        System.out.println(
                                "Telegram notification sent successfully."
                        );

                    } else {

                        System.out.println(
                                "Failed to send Telegram notification."
                        );
                    }

                    System.out.println(
                            "\nMonitoring stopped: Movie found."
                    );

                    break;
                }

                // Send Telegram notification if access is blocked.
                if (accessBlocked) {

                    System.out.println("\nACCESS DENIED BY BOOKMYSHOW!");

                    String message =
                            "⚠️ BOOKMYSHOW ACCESS DENIED!\n\n"
                                    + "📍 Cinema: " + CINEMA_NAME + "\n"
                                    + "🕒 Detected at: " + timestamp + "\n\n"
                                    + "BookMyShow has blocked access to the cinema page.\n"
                                    + "The movie monitor has stopped.\n\n"
                                    + "You may need to check the application manually.";

                    boolean notificationSent =
                            telegramService.sendMessage(message);

                    if (notificationSent) {

                        System.out.println(
                                "Access-denied notification sent successfully."
                        );

                    } else {

                        System.out.println(
                                "Failed to send access-denied notification."
                        );
                    }

                    System.out.println(
                            "\nMonitoring stopped: Access blocked."
                    );

                    break;
                }

                System.out.println("\nNext check in 5 minutes...");

                Thread.sleep(CHECK_INTERVAL_MS);

                cycle++;
            }

        } finally {

            System.out.println("\nMonitoring stopped.");
        }
    }

    /**
     * Generates the cinema URL using the current date in IST.
     *
     * Example:
     * November 29, 2026 -> /20261129
     * November 30, 2026 -> /20261130
     * December 1, 2026  -> /20261201
     */
    private static String getCinemaUrl() {

        String currentDate = LocalDate.now(INDIA_ZONE)
                .format(URL_DATE_FORMAT);

        return CINEMA_BASE_URL + currentDate;
    }

    private static boolean isAccessBlocked(Page page) {

        String pageText = page.locator("body")
                .innerText()
                .replaceAll("\\s+", " ")
                .toLowerCase();

        return pageText.contains("sorry, you have been blocked")
                || pageText.contains("unable to access bookmyshow.com")
                || pageText.contains("access denied");
    }

    private static CheckResult checkDate(
            Page page,
            String day,
            String month
    ) {

        String dateLabel = day + " " + month;

        System.out.println("\nChecking " + dateLabel + "...");

        Locator targetDate = page.locator(
                "div[role='button']"
                        + ":has(span:text-is('" + day + "'))"
                        + ":has(span:text-is('" + month + "'))"
        );

        // Navigate forward through the date selector.
        for (int i = 0; i < 20 && targetDate.count() == 0; i++) {

            Locator nextArrow = page.locator(
                    "div.sc-1vwkr8r-1.jMxHQN"
                            + ":has(svg[style*='rotate(180deg)'])"
            );

            if (nextArrow.count() == 0) {

                return CheckResult.DATE_NOT_AVAILABLE;
            }

            nextArrow.first().click();

            page.waitForTimeout(700);

            if (isAccessBlocked(page)) {

                return CheckResult.ACCESS_BLOCKED;
            }
        }

        if (targetDate.count() == 0) {

            return CheckResult.DATE_NOT_AVAILABLE;
        }

        // Select the requested date.
        targetDate.first().click();

        page.waitForTimeout(3000);

        if (isAccessBlocked(page)) {

            return CheckResult.ACCESS_BLOCKED;
        }

        System.out.println("Selected " + dateLabel);

        // Read rendered cinema page text.
        String pageText = page.locator("body").innerText();

        // Normalize consecutive whitespace.
        String normalizedText = pageText.replaceAll("\\s+", " ");

        boolean found = MOVIE_PATTERN.matcher(normalizedText).find();

        if (found) {

            System.out.println(
                    "FOUND Avengers: Doomsday on " + dateLabel
            );

            return CheckResult.MOVIE_FOUND;

        } else {

            System.out.println(
                    "Avengers: Doomsday not found on " + dateLabel
            );

            return CheckResult.MOVIE_NOT_FOUND;
        }
    }
}