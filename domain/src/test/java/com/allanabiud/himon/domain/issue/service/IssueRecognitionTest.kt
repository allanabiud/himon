package com.allanabiud.himon.domain.issue.service

import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.domain.issue.service.IssueRecognition.IssueNumbering
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode

@Execution(ExecutionMode.CONCURRENT)
class IssueRecognitionTest {

    @Test
    fun `Basic Ch prefix`() {
        assertNumbers(
            "Mokushiroku Alice",
            "Mokushiroku Alice Vol.1 Ch.4: Misrepresentation" to IssueNumbering("1", "4"),
        )
    }

    @Test
    fun `Basic Ch prefix with space after period`() {
        assertNumbers(
            "Mokushiroku Alice",
            "Mokushiroku Alice Vol. 1 Ch. 4: Misrepresentation" to IssueNumbering("1", "4"),
        )
    }

    @Test
    fun `Basic Ch prefix with decimal`() {
        assertNumbers(
            "Mokushiroku Alice",
            "Mokushiroku Alice Vol.1 Ch.4.1: Misrepresentation" to IssueNumbering("1", "4.1"),
        )
        assertNumbers(
            "Mokushiroku Alice",
            "Mokushiroku Alice Vol.1 Ch.4.4: Misrepresentation" to IssueNumbering("1", "4.4"),
        )
    }

    @Test
    fun `Basic Ch prefix with alpha postfix`() {
        assertNumbers(
            "Mokushiroku Alice",
            "Mokushiroku Alice Vol.1 Ch.4.a: Misrepresentation" to IssueNumbering("1", "4a"),
        )
        assertNumbers(
            "Mokushiroku Alice",
            "Mokushiroku Alice Vol.1 Ch.4.b: Misrepresentation" to IssueNumbering("1", "4b"),
        )
        assertNumbers(
            "Mokushiroku Alice",
            "Mokushiroku Alice Vol.1 Ch.4.extra: Misrepresentation" to IssueNumbering("1", "4.99"),
        )
    }

    @Test
    fun `Name containing one number`() {
        assertNumbers("Bleach", "Bleach 567 Down With Snowwhite" to IssueNumbering(null, "567"))
    }

    @Test
    fun `Name containing one number and decimal`() {
        assertNumbers("Bleach", "Bleach 567.1 Down With Snowwhite" to IssueNumbering(null, "567.1"))
        assertNumbers("Bleach", "Bleach 567.4 Down With Snowwhite" to IssueNumbering(null, "567.4"))
    }

    @Test
    fun `Name containing one number and alpha`() {
        assertNumbers("Bleach", "Bleach 567.a Down With Snowwhite" to IssueNumbering(null, "567a"))
        assertNumbers("Bleach", "Bleach 567.b Down With Snowwhite" to IssueNumbering(null, "567b"))
        assertNumbers("Bleach", "Bleach 567.extra Down With Snowwhite" to IssueNumbering(null, "567.99"))
    }

    @Test
    fun `Issue containing series title and number`() {
        assertNumbers("Solanin", "Solanin 028 Vol. 2" to IssueNumbering("2", "28"))
    }

    @Test
    fun `Issue containing series title and number decimal`() {
        assertNumbers("Solanin", "Solanin 028.1 Vol. 2" to IssueNumbering("2", "28.1"))
        assertNumbers("Solanin", "Solanin 028.4 Vol. 2" to IssueNumbering("2", "28.4"))
    }

    @Test
    fun `Issue containing series title and number alpha`() {
        assertNumbers("Solanin", "Solanin 028.a Vol. 2" to IssueNumbering("2", "28a"))
        assertNumbers("Solanin", "Solanin 028.b Vol. 2" to IssueNumbering("2", "28b"))
        assertNumbers("Solanin", "Solanin 028.extra Vol. 2" to IssueNumbering("2", "28.99"))
    }

    @Test
    fun `Extreme case`() {
        assertNumbers("Onepunch-Man", "Onepunch-Man Punch Ver002 028" to IssueNumbering(null, "28"))
    }

    @Test
    fun `Extreme case with decimal`() {
        assertNumbers("Onepunch-Man", "Onepunch-Man Punch Ver002 028.1" to IssueNumbering(null, "28.1"))
        assertNumbers("Onepunch-Man", "Onepunch-Man Punch Ver002 028.4" to IssueNumbering(null, "28.4"))
    }

    @Test
    fun `Extreme case with alpha`() {
        assertNumbers("Onepunch-Man", "Onepunch-Man Punch Ver002 028.a" to IssueNumbering(null, "28a"))
        assertNumbers("Onepunch-Man", "Onepunch-Man Punch Ver002 028.b" to IssueNumbering(null, "28b"))
        assertNumbers("Onepunch-Man", "Onepunch-Man Punch Ver002 028.extra" to IssueNumbering(null, "28.99"))
    }

    @Test
    fun `Issue containing dot v2`() {
        assertNumbers("random", "Vol.1 Ch.5v.2: Alones" to IssueNumbering("1", "5"))
    }

    @Test
    fun `Number in series title`() {
        assertNumbers("Ayame 14", "Ayame 14 1 - The summer of 14" to IssueNumbering(null, "1"))
    }

    @Test
    fun `Space between ch x`() {
        assertNumbers(
            "Mokushiroku Alice",
            "Mokushiroku Alice Vol.1 Ch. 4: Misrepresentation" to IssueNumbering("1", "4"),
        )
    }

    @Test
    fun `Issue title with ch substring`() {
        assertNumbers("Ayame 14", "Vol.1 Ch.1: March 25 (First Day Cohabiting)" to IssueNumbering("1", "1"))
    }

    @Test
    fun `Issue containing multiple zeros`() {
        assertNumbers("random", "Vol.001 Ch.003: Kaguya Doesn't Know Much" to IssueNumbering("1", "3"))
    }

    @Test
    fun `Issue with version before number`() {
        assertNumbers(
            "Onepunch-Man",
            "Onepunch-Man Punch Ver002 086 : Creeping Darkness [3]" to IssueNumbering(null, "86"),
        )
    }

    @Test
    fun `Version attached to issue number`() {
        assertNumbers("Ansatsu Kyoushitsu", "Ansatsu Kyoushitsu 011v002: Assembly Time" to IssueNumbering(null, "11"))
    }

    /**
     * Case where the issue title contains the issue
     * But wait it's not actual the issue number.
     */
    @Test
    fun `Number after series title with issue in issue title case`() {
        assertNumbers("Tokyo ESP", "Tokyo ESP 027: Part 002: Chapter 001" to IssueNumbering(null, "27b"))
    }

    /**
     * Case where the issue title contains the unwanted tag
     * But follow by issue number.
     */
    @Test
    fun `Number after unwanted tag`() {
        assertNumbers("One-punch Man", "Mag Version 195.5" to IssueNumbering(null, "195.5"))
    }

    @Test
    fun `Unparseable issue`() {
        assertNumbers("random", "Foo" to IssueNumbering(null, null))
    }

    @Test
    fun `Issue with time in title`() {
        assertNumbers("random", "Fairy Tail 404: 00:00" to IssueNumbering(null, "404"))
    }

    @Test
    fun `Issue with alpha without dot`() {
        assertNumbers("random", "Asu No Yoichi 19a" to IssueNumbering(null, "19a"))
    }

    @Test
    fun `Issue title containing extra and vol`() {
        assertNumbers("Fairy Tail", "Fairy Tail 404.extravol002" to IssueNumbering(null, "404.99"))
        assertNumbers("Fairy Tail", "Fairy Tail 404 extravol002" to IssueNumbering(null, "404.99"))
    }

    @Test
    fun `Issue title containing omake (japanese extra) and vol`() {
        assertNumbers("Fairy Tail", "Fairy Tail 404.omakevol002" to IssueNumbering(null, "404.98"))
        assertNumbers("Fairy Tail", "Fairy Tail 404 omakevol002" to IssueNumbering(null, "404.98"))
    }

    @Test
    fun `Issue title containing special and vol`() {
        assertNumbers("Fairy Tail", "Fairy Tail 404.specialvol002" to IssueNumbering(null, "404.97"))
        assertNumbers("Fairy Tail", "Fairy Tail 404 specialvol002" to IssueNumbering(null, "404.97"))
    }

    @Test
    fun `Issue title containing commas`() {
        assertNumbers("One Piece", "One Piece 300,a" to IssueNumbering(null, "300a"))
        assertNumbers("One Piece", "One Piece Ch,123,extra" to IssueNumbering(null, "123.99"))
        assertNumbers("One Piece", "One Piece the sunny, goes swimming 024,005" to IssueNumbering(null, "24.005"))
    }

    @Test
    fun `Issue title containing hyphens`() {
        assertNumbers("Solo Leveling", "ch 122-a" to IssueNumbering(null, "122a"))
        assertNumbers("Solo Leveling", "Solo Leveling Ch.123-extra" to IssueNumbering(null, "123.99"))
        assertNumbers("Solo Leveling", "Solo Leveling, 024-005" to IssueNumbering(null, "24.005"))
        assertNumbers("Solo Leveling", "Ch.191-200 Read Online" to IssueNumbering(null, "191.2"))
    }

    @Test
    fun `Issues containing season`() {
        assertNumbers("D.I.C.E", "D.I.C.E[Season 001] Ep. 007" to IssueNumbering("1", "7"))
    }

    @Test
    fun `Issues in format sx - issue xx`() {
        assertNumbers("The Gamer", "S3 - Chapter 20" to IssueNumbering("3", "20"))
    }

    @Test
    fun `Issues ending with s`() {
        assertNumbers("One Outs", "One Outs 001" to IssueNumbering(null, "1"))
    }

    @Test
    fun `Issues containing ordinals`() {
        val seriesTitle = "The Sister of the Woods with a Thousand Young"

        assertNumbers(seriesTitle, "The 1st Night" to IssueNumbering(null, "1"))
        assertNumbers(seriesTitle, "The 2nd Night" to IssueNumbering(null, "2"))
        assertNumbers(seriesTitle, "The 3rd Night" to IssueNumbering(null, "3"))
        assertNumbers(seriesTitle, "The 4th Night" to IssueNumbering(null, "4"))
    }

    @Test
    fun `Parts are letters`() {
        assertNumbers("Chapter 1.5 Part I" to IssueNumbering(null, "1.5a"))
        assertNumbers("Chapter 1.5 Part II" to IssueNumbering(null, "1.5b"))
        assertNumbers("Chapter 12 Part 3" to IssueNumbering(null, "12c"))
        assertNumbers("Vol.2 Chapter 7 - Part IV" to IssueNumbering("2", "7d"))
        assertNumbers("Part 3" to IssueNumbering(null, "3"))
    }

    @Test
    fun `Numbers are turned into doubles`() {
        IssueRecognition.toDouble("12") shouldBe 12.0
        IssueRecognition.toDouble("10.5") shouldBe 10.5
        IssueRecognition.toDouble("19a") shouldBe 19.1
        IssueRecognition.toDouble("19i") shouldBe 19.9
        IssueRecognition.toDouble("1.5a") shouldBe 1.5
        IssueRecognition.toDouble("-2") shouldBe -2.0
    }

    @Test
    fun `Volume is not taken as the issue number`() {
        assertNumbers("Mokushiroku Alice", "Mokushiroku Alice Vol.3" to IssueNumbering("3", null))
        assertNumbers("Mokushiroku Alice", "Vol.3 12" to IssueNumbering("3", "12"))
    }

    @Test
    fun `Seasons are volumes`() {
        assertNumbers("Vol-3 Chapter 2" to IssueNumbering("3", "2"))
        assertNumbers("Mob's 100" to IssueNumbering(null, "100"))
    }

    @Test
    fun `Volumes are only taken from the name`() {
        assertNumbers(
            "Vol.2 Ch.5" to IssueNumbering("2", "5"),
            "Ch.4" to IssueNumbering(null, "4"),
            "Vol.2 Ch.3" to IssueNumbering("2", "3"),
        )
    }

    @Test
    fun `Years are not taken as the issue number`() {
        assertNumbers(
            "Green Lantern Corps",
            "Green Lantern Corps v03 Guy Gardener - Born Again TPB 2026" to IssueNumbering("3", null),
        )
        assertNumbers("Batman", "Batman (2025) 001" to IssueNumbering(null, "1"))
        assertNumbers("Batman", "Batman 001 (2025)" to IssueNumbering(null, "1"))
    }

    @Test
    fun `Numbers that look like a year are kept after an issue prefix`() {
        assertNumbers("2000 AD", "2000 AD #1950" to IssueNumbering(null, "1950"))
        assertNumbers("2000 AD", "2000 AD Issue 2001 (2016)" to IssueNumbering(null, "2001"))
        assertNumbers("Detective Conan", "Detective Conan Chapter 1999.5" to IssueNumbering(null, "1999.5"))
    }

    @Test
    fun `Numbers every similar name shares are ignored`() {
        assertNumbers(
            "Group 2 Chapter 387" to IssueNumbering(null, "387"),
            "Group 2 Chapter 386" to IssueNumbering(null, "386"),
            "Group 2 Chapter 385" to IssueNumbering(null, "385"),
        )
    }

    @Test
    fun `Shared numbers after an issue prefix are kept`() {
        assertNumbers(
            "Chapter 5 Part 3" to IssueNumbering(null, "5c"),
            "Chapter 5 Part 2" to IssueNumbering(null, "5b"),
            "Chapter 5 Part 1" to IssueNumbering(null, "5a"),
        )
    }

    @Test
    fun `Issues without a number fill the missing whole numbers`() {
        assertNumbers(
            "Chapter 4" to IssueNumbering(null, "4"),
            "The Return" to IssueNumbering(null, "3"),
            "Chapter 2" to IssueNumbering(null, "2"),
        )
        assertNumbers(
            "Chapter 5" to IssueNumbering(null, "5"),
            "Rain" to IssueNumbering(null, "4"),
            "Snow" to IssueNumbering(null, "3"),
            "Chapter 2" to IssueNumbering(null, "2"),
        )
    }

    @Test
    fun `Issues without a number go between the issues around them`() {
        assertNumbers(
            "Chapter 11" to IssueNumbering(null, "11"),
            "Bonus: Beach Episode" to IssueNumbering(null, "10.5"),
            "Chapter 10" to IssueNumbering(null, "10"),
        )
        assertNumbers(
            "Chapter 13" to IssueNumbering(null, "13"),
            "Intermission" to IssueNumbering(null, "10.5"),
            "Chapter 10" to IssueNumbering(null, "10"),
        )
        assertNumbers(
            "Chapter 11" to IssueNumbering(null, "11"),
            "Rain" to IssueNumbering(null, "10.6"),
            "Snow" to IssueNumbering(null, "10.5"),
            "Chapter 10" to IssueNumbering(null, "10"),
        )
        assertNumbers(
            "Chapter 4" to IssueNumbering(null, "4"),
            "Side Story" to IssueNumbering(null, "2.5"),
            "Chapter 2" to IssueNumbering(null, "2"),
        )
        assertNumbers(
            "Chapter 3" to IssueNumbering(null, "3"),
            "Extra" to IssueNumbering(null, "2.6"),
            "Chapter 2.5" to IssueNumbering(null, "2.5"),
        )
        assertNumbers(
            "Chapter 3" to IssueNumbering(null, "3"),
            "Extra" to IssueNumbering(null, "2.95"),
            "Chapter 2.9" to IssueNumbering(null, "2.9"),
        )
    }

    @Test
    fun `Issues without a number at the ends`() {
        assertNumbers(
            "Afterword" to IssueNumbering(null, "100.5"),
            "Chapter 100" to IssueNumbering(null, "100"),
        )
        assertNumbers(
            "Hiatus Announcement" to IssueNumbering(null, null),
            "Chapter 100" to IssueNumbering(null, "100"),
        )
        assertNumbers(
            "Chapter 1" to IssueNumbering(null, "1"),
            "Prologue" to IssueNumbering(null, "0"),
        )
        assertNumbers(
            "Chapter 1" to IssueNumbering(null, "1"),
            "Character Profiles" to IssueNumbering(null, null),
        )
    }

    @Test
    fun `A prologue before issues in volumes is in volume 0`() {
        assertNumbers(
            "Vol.1 Ch.1" to IssueNumbering("1", "1"),
            "Prologue" to IssueNumbering("0", "0"),
        )
        assertNumbers(
            "Vol.1 Ch.1" to IssueNumbering("1", "1"),
            "Vol.2 Prologue" to IssueNumbering("2", "0"),
        )
    }

    @Test
    fun `Issues without a number are only numbered within a volume`() {
        assertNumbers(
            "Vol.1 Ch.3" to IssueNumbering("1", "3"),
            "Rain" to IssueNumbering(null, "2"),
            "Vol.1 Ch.1" to IssueNumbering("1", "1"),
        )
        assertNumbers(
            "Vol.2 Ch.3" to IssueNumbering("2", "3"),
            "Rain" to IssueNumbering(null, null),
            "Vol.1 Ch.1" to IssueNumbering("1", "1"),
        )
        assertNumbers(
            "Vol.2 Ch.3" to IssueNumbering("2", "3"),
            "Vol.2 Rain" to IssueNumbering("2", null),
            "Ch.1" to IssueNumbering(null, "1"),
        )
        assertNumbers(
            "Vol.2 Ch.3" to IssueNumbering("2", "3"),
            "Vol.1 Rain" to IssueNumbering("1", null),
            "Vol.2 Ch.1" to IssueNumbering("2", "1"),
        )
        assertNumbers(
            "Extra" to IssueNumbering(null, "10.5"),
            "Vol.2 Ch.10" to IssueNumbering("2", "10"),
        )
        assertNumbers(
            "Vol.2 Extra" to IssueNumbering("2", "10.5"),
            "Vol.2 Ch.10" to IssueNumbering("2", "10"),
        )
        assertNumbers(
            "Vol.3 Extra" to IssueNumbering("3", null),
            "Vol.2 Ch.10" to IssueNumbering("2", "10"),
        )
    }

    @Test
    fun `Numbers from the source are kept`() {
        val issues = listOf(
            Issue.create().copy(name = "Vol.1 Chapter 3", issueNumber = 7.0),
            Issue.create().copy(name = "Chapter 2", issueNumber = -1.0),
        )

        IssueRecognition.parseIssueNumbers("", issues) shouldBe
            listOf(IssueNumbering("1", "7"), IssueNumbering(null, "2"))
    }

    private fun assertNumbers(vararg expected: Pair<String, IssueNumbering>) = assertNumbers("", *expected)

    /**
     * Asserts the numbers recognized for issues with the given names, listed from the most to the least recent.
     */
    private fun assertNumbers(seriesTitle: String, vararg expected: Pair<String, IssueNumbering>) {
        val issues = expected.map { (name, _) -> Issue.create().copy(name = name, issueNumber = -1.0) }
        IssueRecognition.parseIssueNumbers(seriesTitle, issues) shouldBe expected.map { it.second }
    }
}
