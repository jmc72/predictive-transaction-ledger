package com.jmc.prediction.algorithm.detector;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.text.similarity.JaroWinklerSimilarity;
import org.springframework.stereotype.Component;

/**
 * Provides fuzzy string matching capabilities for transaction description analysis.
 * Uses the Jaro-Winkler similarity algorithm to match transaction descriptions that are
 * similar but not identical, enabling pattern detection across variations in merchant names,
 * reference numbers, and formatting.
 *
 * <p>Key features:
 * <ul>
 * <li>Normalizes descriptions by removing numbers, special characters, and standardizing case</li>
 * <li>Uses Jaro-Winkler similarity for robust string matching</li>
 * <li>Configurable similarity threshold for pattern matching</li>
 * <li>Handles common variations like domain suffixes and reference numbers</li>
 * </ul>
 *
 * <p>Example: "TESCO STORES 3456 LONDON" and "TESCO STORES 7891 MANCHESTER" would be
 * considered similar enough to group together as the same recurring pattern.
 */
@Component
@Slf4j
public class FuzzyMatcher {

  protected static final double SIMILARITY_THRESHOLD = 0.85; // 85% similar
  private static final Pattern NUMBER_PATTERN = Pattern.compile("\\d+");
  private static final Pattern SPECIAL_CHARS = Pattern.compile("[^A-Za-z\\s]");
  private static final Pattern DOMAIN_SUFFIX = Pattern.compile("\\.COM|\\.CO\\.UK");

  private static final JaroWinklerSimilarity JARO_WINKLER = new JaroWinklerSimilarity();

  /**
   * Normalizes a transaction description for consistent fuzzy matching.
   * Applies a series of transformations to remove variable elements like reference numbers,
   * locations, and formatting variations while preserving the core merchant/purpose identity.
   *
   * <p>Normalization steps:
   * <ol>
   * <li>Convert to uppercase for case-insensitive comparison</li>
   * <li>Remove all numeric characters (reference numbers, amounts)</li>
   * <li>Remove domain suffixes (.COM, .CO.UK)</li>
   * <li>Remove special characters and punctuation</li>
   * <li>Normalize whitespace to single spaces</li>
   * </ol>
   *
   * @param description the raw transaction description to normalize
   * @return the normalized description suitable for fuzzy matching, or empty string if input is null/empty
   */
  public String normalize(String description) {
    if (description == null || description.isEmpty()) {
      return "";
    }

    String normalized = description.toUpperCase(Locale.UK);

    normalized = NUMBER_PATTERN.matcher(normalized).replaceAll("");
    normalized = DOMAIN_SUFFIX.matcher(normalized).replaceAll(" ");
    normalized = SPECIAL_CHARS.matcher(normalized).replaceAll(" ");
    normalized = normalized.trim().replaceAll("\\s+", " ");

    log.debug("Normalized '{}' to '{}'", description, normalized);
    return normalized;
  }

  /**
   * Calculates the similarity score between two transaction descriptions.
   * Uses the Jaro-Winkler similarity algorithm on normalized descriptions to provide
   * a robust measure of how similar two transaction descriptions are.
   *
   * <p>The Jaro-Winkler algorithm is particularly effective for short strings and
   * gives higher scores to strings that match from the beginning, making it ideal
   * for merchant names and transaction descriptions.
   *
   * @param desc1 the first description to compare
   * @param desc2 the second description to compare
   * @return similarity score between 0.0 (completely different) and 1.0 (identical)
   */
  public double calculateSimilarity(String desc1, String desc2) {
    String normalized1 = normalize(desc1);
    String normalized2 = normalize(desc2);

    if (normalized1.isEmpty() || normalized2.isEmpty()) {
      return 0.0;
    }

    double score = JARO_WINKLER.apply(normalized1, normalized2);
    log.debug("Similarity between '{}' and '{}': {}",
        normalized1, normalized2, score);

    return score;
  }

  /**
   * Finds the best matching canonical description from a set of existing patterns.
   * Compares the input description against all existing pattern descriptions and
   * returns the best match if it exceeds the similarity threshold.
   *
   * <p>This method enables grouping of similar transactions under a single canonical
   * description, which is essential for pattern detection. For example, multiple
   * transactions at the same merchant with different reference numbers would be
   * grouped under one canonical description.
   *
   * @param description      the transaction description to match against existing patterns
   * @param existingPatterns the set of canonical descriptions from previously detected patterns
   * @return the best matching canonical description if similarity exceeds threshold, null otherwise
   */
  public String findMatchingPattern(String description, Set<String> existingPatterns) {
    double maxSimilarity = 0.0;
    String bestMatch = null;

    for (String pattern : existingPatterns) {
      double similarity = calculateSimilarity(description, pattern);
      if (similarity > maxSimilarity && similarity >= SIMILARITY_THRESHOLD) {
        maxSimilarity = similarity;
        bestMatch = pattern;
      }
    }

    log.debug("Best match for '{}': '{}' (similarity: {})",
        description, bestMatch, maxSimilarity);

    return bestMatch;
  }
}