/**
 * Controller layer responsible for HTTP request handling and REST routing.
 * 
 * Future implementations in this package will include:
 * - AuthController: /api/login, /api/register, /api/logout
 * - JobController: /api/jobs, /api/jobs/{id}, /api/client/post-job
 * - ApplicationController: /api/apply, /api/applications/{id}
 * - CareerIntelligenceController: /api/career-intelligence/{appId}, /api/career-intelligence/simulate
 * - AdminController: /api/admin/stats, /api/admin/audit-logs
 * - ProfileController: /api/profile, /api/profile/update
 * 
 * All controllers will use Core Java {@link com.sun.net.httpserver.HttpHandler}.
 */
package com.aijobscreening.controller;
