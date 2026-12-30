package com.baiju13.attendx.dto;

import java.util.UUID;

public record RosterEntryResponse(UUID studentId, String fullName, String rollNumber,
                                  long present, long late, long absent, double percentage) {
}
