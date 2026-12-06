package com.campus.Campus_Connect.features.map.dto.response;

import com.campus.Campus_Connect.features.event.entity.enums.RegistrationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RegistrationBootstrapResponse {
    private RegistrationType registrationType;
    private String registrationLink;
}
