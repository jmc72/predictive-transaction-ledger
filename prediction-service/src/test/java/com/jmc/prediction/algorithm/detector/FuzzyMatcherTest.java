package com.jmc.prediction.algorithm.detector;

import static com.jmc.prediction.algorithm.detector.FuzzyMatcher.SIMILARITY_THRESHOLD;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class FuzzyMatcherTest {

  @InjectMocks
  FuzzyMatcher matcher;

  @Test
  void shouldNormalize() {
    assertThat(matcher.normalize("Netflix.COM #12345")).isEqualTo("NETFLIX");
    assertThat(matcher.normalize("AMAZON PRIME  ")).isEqualTo("AMAZON PRIME");
    assertThat(matcher.normalize("AMAZON PRIME Video 1234")).isEqualTo("AMAZON PRIME VIDEO");
  }

  @Test
  void shouldCalculateSimilarity() {
    assertThat(matcher.calculateSimilarity(
        "STARBUCKS #12345 Ormeau Rd",
        "STARBUCKS #67890 Belfast"
    )).isGreaterThanOrEqualTo(SIMILARITY_THRESHOLD);

    assertThat(matcher.calculateSimilarity(
        "STARBUCKS #12345 Ormeau Rd",
        "STARBUCKS.COM #11223 University"
    )).isGreaterThanOrEqualTo(SIMILARITY_THRESHOLD);

    assertThat(matcher.calculateSimilarity(
        "NETFLIX.COM",
        "NETFLIX STREAMING"
    )).isGreaterThanOrEqualTo(SIMILARITY_THRESHOLD);

    assertThat(matcher.calculateSimilarity(
        "AMAZON PRIME VIDEO 123",
        "AMAZON PRIME VIDEO 456"
    )).isGreaterThanOrEqualTo(SIMILARITY_THRESHOLD);

    assertThat(matcher.calculateSimilarity(
        "STARBUCKS ORMEAU",
        "SAINSBURYS FORRESTSIDE"
    )).isLessThan(SIMILARITY_THRESHOLD);
  }

  @Test
  void shouldFindBestMatch() {
    List<String> descriptions = List.of(
        "STARBUCKS #12345 CITY CENTRE",
        "NETFLIX.COM",
        "STARBUCKS #67890 ORMEAU",
        "NETFLIX STREAMING SERVICE",
        "STARBUCKS STORE #11223",
        "AMAZON PRIME VIDEO"
    );
    String bestMatch = matcher.findMatchingPattern("NETFLIX", new HashSet<>(descriptions));
    assertEquals("NETFLIX.COM", bestMatch);
  }
}
