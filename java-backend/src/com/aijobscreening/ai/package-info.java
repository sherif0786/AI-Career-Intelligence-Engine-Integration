/**
 * AI integration layer for semantic resume evaluation and career intelligence analysis.
 * 
 * Future implementations in this package will include:
 * - GeminiClient: Performs HTTP requests via Core Java java.net.http.HttpClient to the Gemini API (gemini-2.0-flash).
 * - SemanticScreeningEngine: Evaluates resume content against job requirements and extracts decision/reasons.
 * - HeuristicScreeningEngine: Provides keyword density and threshold analysis (fallback when API is unavailable).
 * - HeuristicCareerEngine: Deterministic multi-dimensional scoring and roadmap generation fallback.
 * - InterviewQuestionGenerator: Generates role-tailored technical, coding, HR, and scenario questions.
 */
package com.aijobscreening.ai;
