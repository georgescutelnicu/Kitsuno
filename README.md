# Kitsuno

<p align="center">
  <img src="extras/banner_repo.png" alt="Kitsuno Banner" width="333">
</p>

Kitsuno is a free platform for learning Japanese. Study hiragana and katakana, climb the kanji grade by grade with animated stroke order, follow short grammar lessons, see words used in real example sentences and turn everything you learn into your own flashcards.

## Explore
Explore Kitsuno and its features through the links below:
<br><br>
<a href="https://kitsuno.help/">
    <img src="https://img.shields.io/badge/Kitsuno-000?logo=render&logoColor=fff&style=for-the-badge"></img>
</a>
<br>
<a href="https://kitsuno.help/v1/swagger-ui/index.html">
    <img src="https://img.shields.io/badge/Kitsuno API-85EA2D?logo=swagger&logoColor=000&style=for-the-badge"></img>
</a>
<br><br>

## About

Kitsuno puts the essentials of early Japanese study in one place, with no ads and no paywall:

- **Hiragana and Katakana**: Full charts with audio pronunciation, mnemonics, dakuten and yōon variants and a practice mode to test yourself.
- **Kanji by Grade**: Browse kanji grade by grade with animated, color-coded stroke order, onyomi and kunyomi readings, meanings and common vocabulary.
- **Grammar Lessons**: Short, numbered lessons with clear rules and examples. Follow them in order, one step at a time.
- **Vocabulary Search**: Look up a word and see it used in real example sentences, powered by the Jotoba API.
- **Custom Flashcards**: Create a flashcard from any kanji with up to four vocabulary words and your own notes. Search your collection, flip cards to read your notes and open full details in one click.
- **Flashcard Export**: Export your flashcards to Anki, CSV or JSON.
- **Japanese Input Helper**: Type a word in romaji while filling in flashcard vocabulary and pick the hiragana, katakana or kanji version from a list of suggestions.
- **Kitsuno API**: Access kana, kanji and your flashcards over a simple REST API.
- **Completely Free**: All features, tools and resources are free to use.

## Technologies Used

**Front-End Development:** HTML, CSS, JS, Thymeleaf.<br>
**Back-End Development:** Java (Spring Boot), Spring Security, PostgreSQL, Python (genanki).<br>
**Containerization:** Docker.<br>
**Deployment:** Render.<br>
**API Docs:** SpringDoc OpenAPI.<br>
**API Integration:** Jotoba API, Google Input Tools.

# Kitsuno API

## Authorization

All API requests require a generated API key. You can find your API key or generate a new one in your profile tab after registering.
To authenticate an API request, provide your API key in the `API-KEY` header.

| Headers       | Parameter    | Description                                        |
| ------------- | ------------ | -------------------------------------------------- |
| API-KEY | api_key   | **Required**. Your Kitsuno API key.               |

Example request:

```
curl -H "API-KEY: your-key-here" https://kitsuno.help/api/kanji/12
```

## Request Methods

| Method   | Description                                                              |
| -------- | ------------------------------------------------------------------------ |
| GET    | Used to retrieve a single item or a collection of items.                 |
| POST   | Used when creating new items.                                            |
| PUT    | Used to update one or more fields on an item.                            |
| DELETE | Used to delete an item.                                                  |

## Endpoints

| Method   | URL                                           | Description                                              | Parameters                                             |
| -------- | --------------------------------------------- | -------------------------------------------------------- | ------------------------------------------------------ |
| GET    | /api/hiragana                               | Retrieve a list of all Hiragana characters.              | - / -                                                  |
| GET    | /api/hiragana/{romaji}                      | Retrieve a specific Hiragana character by romaji.        | romaji (Hiragana romaji character)                     |
| GET    | /api/katakana                               | Retrieve a list of all Katakana characters.              | - / -                                                  |
| GET    | /api/katakana/{romaji}                      | Retrieve a specific Katakana character by romaji.        | romaji (Katakana romaji character)                     |
| GET    | /api/kanji                                  | Retrieve a list of all Kanji characters.                 | - / -                                                  |
| GET    | /api/kanji/{id}                             | Retrieve a specific Kanji character by ID.               | id (Kanji character ID)                                |
| GET    | /api/flashcards                             | Retrieve all your flashcards.                            | - / -                                                  |
| GET    | /api/flashcards/{flashcardId}               | Retrieve one of your flashcards by ID.                   | flashcardId (ID of the flashcard)                      |
| POST   | /api/flashcards                             | Create a new flashcard.                                  | Flashcard data (check API Docs)                        |
| PUT    | /api/flashcards/{flashcardId}               | Update an existing flashcard by ID.                      | flashcardId (ID of the flashcard), Updated flashcard data (check API Docs) |
| DELETE | /api/flashcards/{flashcardId}               | Delete a flashcard by ID.                                | flashcardId (ID of the flashcard to delete)            |

## HTTP Response Status Codes

| Code  | Title                     | Description                                                       |
| ----- | ------------------------- | ----------------------------------------------------------------- |
| 200 | OK                      | Successful request.                                               |
| 201 | Created                 | Successfully created a new resource.                              |
| 400 | Bad Request             | Invalid request or request parameters.                            |
| 401 | Unauthorized            | Unauthorized access. API key is missing or invalid.               |
| 404 | Not Found               | Resource not found.                                               |
| 500 | Internal Server Error   | Internal server error.                                            |

## Examples

Kana (hiragana & katakana) response format:<br>

```
{
  "id": 1,
  "character": "あ",
  "romaji": "a",
  "audio": "https://files.tofugu.com/articles/japanese/2014-06-30-learn-hiragana/あ.mp3",
  "mnemonic": "https://upload.wikimedia.org/wikipedia/commons/thumb/d/d9/01-A.png/500px-01-A.png",
  "story": "あ is an Astronaut.",
  "strokeOrder": "https://upload.wikimedia.org/wikipedia/commons/d/d8/Hiragana_%E3%81%82_stroke_order_animation.gif?20100306181611"
}
```

<br>Kanji response format:<br>

```
{
  "id": 12,
  "character": "日",
  "strokeCount": 4,
  "grade": 1,
  "meanings": "day, sun, Japan, counter for days",
  "onyomiReadings": [
    "ニチ",
    "ジツ"
  ],
  "kunyomiReadings": [
    "ひ",
    "-び",
    "-か"
  ],
  "strokeOrderSvg": "https://cdn.jsdelivr.net/gh/KanjiVG/kanjivg/kanji/065e5.svg",
  "vocab": [
    "日[ひ]にち【date; number of days】",
    "日[ひ]【sun, sunshine; day, date】",
    "日[にっ]ソ【Japan & Soviet Union, Japanese-Soviet】",
    "日給[にっきゅう]【daily wage】",
    "平日[へいじつ]【weekday】",
    "三日[みっか] 前[まえ]【three days ago】"
  ]
}
```

Each `vocab` entry is a word with its reading in square brackets, followed by the meaning in 【 】. `strokeOrderSvg` links to the KanjiVG file for the character.

<br>Flashcard response format:<br>

```
{
  "id": 28,
  "kanjiCharacter": "日",
  "kanjiGrade": 1,
  "kanjiMeanings": "day, sun, Japan, counter for days",
  "onyomiReadings": [
    "ニチ",
    "ジツ"
  ],
  "kunyomiReadings": [
    "ひ",
    "-び",
    "-か"
  ],
  "vocabulary": [
    "まいにち every day",
    "にほんご japanese language",
    "いちにちじゅう all day long"
  ],
  "notes": "Whenever you see 日, remember this window with the sun shining through, starting a brand-new day."
}
```

Each `vocabulary` entry is a word followed by its meaning.

---
## Credits

- **Kanji data and stroke order:** [KanjiVG](https://kanjivg.tagaini.net/), licensed under [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0/).
- **Grammar lessons:** guides and rules adapted from [Yoku.bi](https://yoku.bi/).
- **Kana details:** scraped from [Wikibooks](https://en.wikibooks.org/wiki/Memorizing_the_Hiragana) and [Wikimedia](https://commons.wikimedia.org/wiki/Hiragana) (Hiragana / Katakana).
- **Kana audio pronunciation:** gathered from [Tofugu](https://www.tofugu.com/japanese/learn-hiragana/).
- **Vocabulary and example sentences:** retrieved with the [Jotoba API](https://jotoba.de/docs.html).
- **Japanese input suggestions:** provided by Google Input Tools.
- **Icons:** [Lineicons](https://lineicons.com/).
- **API documentation:** [Swagger UI](https://swagger.io/tools/swagger-ui/) and SpringDoc OpenAPI.

## License

The Kitsuno source code is licensed under the MIT License. Third-party data keeps its own license, for example KanjiVG under CC BY-SA 3.0.

<br>

*Learn Japanese with Kitsuno, one character at a time!*

---
