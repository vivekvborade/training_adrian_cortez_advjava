package com.training;

import java.io.Serializable;

// Kept in the HttpSession after login. Serializable, because Tomcat saves sessions to disk when it stops.
public record User(String username, String displayName, String role) implements Serializable {
}
