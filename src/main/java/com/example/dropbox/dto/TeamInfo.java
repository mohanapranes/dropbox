package com.example.dropbox.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TeamInfo {
    private String name;

    @JsonProperty("team_id")
    private String teamId;

    @JsonProperty("num_licensed_users")
    private int numLicensedUsers;

    @JsonProperty("num_provisioned_users")
    private int numProvisionedUsers;
}