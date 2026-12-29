package br.com.gustavoakira.devconnect.adapters.inbound.controller.devprofile;

import br.com.gustavoakira.devconnect.adapters.inbound.controller.devprofile.dto.DevProfileResponse;
import br.com.gustavoakira.devconnect.adapters.inbound.controller.devprofile.dto.DiscoveryProfileResponse;
import br.com.gustavoakira.devconnect.adapters.inbound.controller.devprofile.dto.SaveDevProfileRequest;
import br.com.gustavoakira.devconnect.adapters.inbound.controller.devprofile.dto.UpdateDevProfileRequest;
import br.com.gustavoakira.devconnect.adapters.outbound.exceptions.EntityNotFoundException;
import br.com.gustavoakira.devconnect.application.domain.DevProfile;
import br.com.gustavoakira.devconnect.application.domain.User;
import br.com.gustavoakira.devconnect.application.domain.exceptions.BusinessException;
import br.com.gustavoakira.devconnect.application.domain.exceptions.ForbiddenException;
import br.com.gustavoakira.devconnect.application.shared.PaginatedResult;
import br.com.gustavoakira.devconnect.application.usecases.devprofile.DevProfileUseCases;
import br.com.gustavoakira.devconnect.application.usecases.devprofile.filters.DevProfileFilter;
import br.com.gustavoakira.devconnect.application.usecases.devprofile.query.DevProfileFindAllQuery;
import br.com.gustavoakira.devconnect.application.usecases.devprofile.query.FindDevProfileByIdQuery;
import br.com.gustavoakira.devconnect.application.usecases.user.DisableUserUseCase;
import br.com.gustavoakira.devconnect.application.usecases.user.FindUserByIdUseCase;
import br.com.gustavoakira.devconnect.application.usecases.user.command.DisableUserCommand;
import br.com.gustavoakira.devconnect.application.usecases.user.query.FindUserByIdQuery;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/v1/dev-profiles")
public class DevProfileController {
    @Autowired
    private DevProfileUseCases cases;

    @Autowired
    private FindUserByIdUseCase findUserByIdUseCase;

    @Autowired
    private DisableUserUseCase disableUserUseCase;

    @PostMapping
    public ResponseEntity<DevProfileResponse> saveDevProfile(@RequestBody @Valid SaveDevProfileRequest request) throws BusinessException, EntityNotFoundException {
        final DevProfile profile = cases.saveDevProfileUseCase().execute(request.toCommand());
        final User user = findUserByIdUseCase.execute(new FindUserByIdQuery(profile.getUserId()));
        return ResponseEntity.created(URI.create("/v1/dev-profiles/"+profile.getId())).body(DevProfileResponse.fromDomain(profile, user));
    }

    @PutMapping
    public ResponseEntity<DevProfileResponse> updateDevProfile(@RequestBody @Valid UpdateDevProfileRequest request) throws BusinessException, EntityNotFoundException {
        final DevProfile profile = cases.updateDevProfileUseCase().execute(request.toCommand(), getLoggedUserId());
        final User user = findUserByIdUseCase.execute(new FindUserByIdQuery(profile.getUserId()));
        return ResponseEntity.ok().body(DevProfileResponse.fromDomain(profile, user));
    }
    /**
     * Legacy endpoint kept for backward compatibility.
     * <p>
     * This endpoint resolves the DevProfile only to obtain the userId and delegates
     * the account deactivation to the User domain.
     * <p>
     * Will be removed once consumers migrate to DELETE /v1/users/me.
     */
    @Deprecated(forRemoval = true)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDevProfile(@PathVariable Long id) throws EntityNotFoundException, BusinessException {
        final DevProfile profile = cases.findDevProfileByIdUseCase().execute(new FindDevProfileByIdQuery(id));
        disableUserUseCase.execute(new DisableUserCommand(profile.getUserId()),getLoggedUserId());
        return ResponseEntity.noContent().build();
    }
    @GetMapping("/{id}")
    public ResponseEntity<DevProfileResponse> getDevProfile(@PathVariable Long id) throws BusinessException, EntityNotFoundException {
        final DevProfile profile=cases.findDevProfileByIdUseCase().execute(new FindDevProfileByIdQuery(id));
        final User user = findUserByIdUseCase.execute(new FindUserByIdQuery(profile.getUserId()));
        return ResponseEntity.ok(DevProfileResponse.fromDomain(profile, user));
    }

    @GetMapping("/profile")
    public ResponseEntity<DevProfileResponse> getProfile() throws BusinessException, EntityNotFoundException {
        final Long userId = getLoggedUserId();
        final User user = findUserByIdUseCase.execute(new FindUserByIdQuery(userId));
        if (!user.isActive()) {
            throw new ForbiddenException("Inactive account");
        }
        final DevProfile profile = cases.findDevProfileByUserIdUseCase().execute(userId);
        return ResponseEntity.ok(DevProfileResponse.fromDomain(profile,user));
    }

    @GetMapping
    public ResponseEntity<PaginatedResult<DevProfileResponse>> findAll(
            @RequestParam(defaultValue = "0") Integer number,
            @RequestParam(defaultValue = "5") Integer size,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String tech,
            @RequestParam(required = false) List<String> stack
    ) throws BusinessException, EntityNotFoundException {
        final PaginatedResult<DevProfile> profiles;

        final boolean hasFilters = (name != null && !name.isBlank()) ||
                (city != null && !city.isBlank()) ||
                (stack != null && !stack.isEmpty());

        if (hasFilters) {
            final DevProfileFilter filter = new DevProfileFilter(name, city, stack);
            profiles = cases.findAllDevProfileWithFilterUseCase().execute(filter, number, size);
        } else {
            profiles = cases.findAllDevProfileUseCase().execute(new DevProfileFindAllQuery(number, size));
        }

        return ResponseEntity.ok(toResponse(profiles));
    }

    @GetMapping("/discovery")
    public PaginatedResult<DiscoveryProfileResponse> discover(
            @RequestParam(defaultValue = "0") int number, @RequestParam(defaultValue = "5") int size,
            @RequestParam(required = false) String name, @RequestParam(required = false) String city,
            @RequestParam(required = false) List<String> stack) throws BusinessException {
        final PaginatedResult<DevProfile> result = cases.findAllDevProfileWithFilterUseCase()
                .discover(new DevProfileFilter(name, city, stack), number, size);
        return new PaginatedResult<>(result.getContent().stream().map(DiscoveryProfileResponse::fromDomain).toList(),
                result.getPage(), result.getSize(), result.getTotalElements());
    }

    private Long getLoggedUserId(){
        return Long.parseLong(SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString());
    }

    private PaginatedResult<DevProfileResponse> toResponse(PaginatedResult<DevProfile> domain) throws BusinessException, EntityNotFoundException {
        final List<DevProfileResponse> profileResponses = new ArrayList<>();
        for(DevProfile profile: domain.getContent()){
            profileResponses.add(DevProfileResponse.fromDomain(profile,findUserByIdUseCase.execute(new FindUserByIdQuery(profile.getUserId()))));
        }
        return new PaginatedResult<>(
                profileResponses,
                domain.getPage(),
                domain.getSize(),
                domain.getTotalElements()
        );
    }
}
