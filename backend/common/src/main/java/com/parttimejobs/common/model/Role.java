package com.parttimejobs.common.model;

/**
 * Account roles shared by every service. The same enum is persisted as a
 * string in each service that owns a user snapshot.
 */
public enum Role {
    /** A job seeker / student looking for part-time work. */
    USER,
    /** An employer who posts jobs and reviews applicants. */
    POSTER,
    /** Platform administrator. */
    ADMIN
}
