package br.com.gustavoakira.devconnect.adapters.inbound.controller.devprofile.dto;

import br.com.gustavoakira.devconnect.application.domain.DevProfile;
import br.com.gustavoakira.devconnect.application.domain.value_object.Address;

import java.util.List;

/** Explicit allowlist for authenticated discovery; never serialize User or Address. */
public record DiscoveryProfileResponse(Long id, String name, String bio, String city, String state,
                                       String country, String githubLink, String linkedinLink, List<String> stack) {
    public static DiscoveryProfileResponse fromDomain(DevProfile profile) {
        final Address address = profile.getAddress();
        return new DiscoveryProfileResponse(profile.getId(), profile.getName(), profile.getBio(),
                address == null ? null : address.getCity(),
                address == null ? null : address.getState(),
                address == null ? null : address.getCountry(),
                profile.getGithubLink(), profile.getLinkedinLink(),
                profile.getStack() == null ? List.of() : List.copyOf(profile.getStack()));
    }
}
