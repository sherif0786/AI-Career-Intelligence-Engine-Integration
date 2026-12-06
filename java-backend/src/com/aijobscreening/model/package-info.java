/**
 * Model layer defining Data Transfer Objects (DTOs) and Domain Entities.
 * 
 * Future implementations in this package will map directly to the SQLite schema:
 * - User: id, username, password hash, role ('client', 'freelancer', 'admin'), company_name, profile attributes.
 * - Job: id, client_id, company_name, title, description, required_skills, experience, budget.
 * - Application: id, job_id, freelancer_id, name, email, resume_filename, resume_text, status, matched_skills.
 * - CareerIntelligenceReport: application_id, overall match score, skill gap, company compatibility, readiness, roadmap, interview questions.
 * - AuditLog: id, user_id, action, details, timestamp.
 */
package com.aijobscreening.model;
