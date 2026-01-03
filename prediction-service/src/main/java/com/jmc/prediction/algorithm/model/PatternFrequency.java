package com.jmc.prediction.algorithm.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum PatternFrequency {
  DAILY(1),
  WEEKLY(7),
  MONTHLY(30),
  QUARTERLY(90),
  YEARLY(365);

  private final int days;

  public static PatternFrequency fromDays(double days) {
    for (PatternFrequency pattern : values()) {
      if (Math.abs(days - pattern.getDays()) <= pattern.getDays() * 0.2d) {
        return pattern;
      }
    }
    return null;
  }
}