package com.allanabiud.himon.presentation.series.components

import com.allanabiud.himon.domain.issue.model.Issue
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class IssueRatingsTest {

    @Test
    fun `unrated issues don't lower the average`() {
        issues(5, 0, 4).averageRating() shouldBe 4.5
        issues(0, 0).averageRating() shouldBe 0.0
        issues().averageRating() shouldBe 0.0
    }

    private fun issues(vararg ratings: Int) = ratings.map { Issue.create().copy(rating = it) }
}
