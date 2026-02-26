🏓 CK Sport Center Telegram Bot

Telegram bot that monitors court availability on the CK Sport Center website and notifies users when matching free slots appear.

Built with Java + Spring Boot.

🚀 Features

Create subscription by sport, date and time range

Automatic slot monitoring (scheduled polling)

Instant Telegram notifications when slot becomes FREE

Duplicate notification prevention (seen_slots)

SQLite or PostgreSQL support

Docker ready

🛠 Tech Stack

 - Java 21

 - Spring Boot

 - Spring Data JPA

 - Jsoup (HTML parsing)

 - TelegramBots API

 - SQLite / PostgreSQL

Docker

⚙️ Configuration

    application.yml

    telegram:
    bot:
    token: YOUR_BOT_TOKEN
    username: YOUR_BOT_USERNAME

    ck:
    base-url: https://example.com

    spring:
    datasource:
    url: jdbc:sqlite:ckbot.db

▶️ Run Locally

    ./mvnw clean package
    java -jar target/ckbot.jar

🐳 Run with Docker

    docker build -t ckbot .
    docker run -d -e TELEGRAM_BOT_TOKEN=YOUR_TOKEN ckbot

🔄 How It Works

User creates subscription

Scheduler polls CK website

HTML is parsed with Jsoup

Matching FREE slots trigger Telegram notification

Slot stored in seen_slots to avoid duplicates

    📌 Example Notification
    🎾 Tennis
    📅 26.02.2026
    🏟 Court 1
    ⏰ 09:00-10:00

    ✅ Slot is now FREE!