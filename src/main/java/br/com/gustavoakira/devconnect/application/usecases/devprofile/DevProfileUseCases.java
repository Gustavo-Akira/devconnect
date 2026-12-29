package br.com.gustavoakira.devconnect.application.usecases.devprofile;

import org.springframework.stereotype.Component;

@Component
public class DevProfileUseCases {
    private final SaveDevProfileUseCase saveDevProfileUseCase;
    private final FindAllDevProfileUseCase findAllDevProfileUseCase;
    private final FindAllDevProfileWithFilterUseCase findAllDevProfileWithFilterUseCase;
    private final FindDevProfileByIdUseCase findDevProfileByIdUseCase;
    private final UpdateDevProfileUseCase updateDevProfileUseCase;
    private final FindDevProfileByUserIdUseCase findDevProfileByUserIdUseCase;

    public DevProfileUseCases(SaveDevProfileUseCase saveDevProfileUseCase, FindAllDevProfileUseCase findAllDevProfileUseCase, FindAllDevProfileWithFilterUseCase findAllDevProfileWithFilterUseCase, FindDevProfileByIdUseCase findDevProfileByIdUseCase, UpdateDevProfileUseCase updateDevProfileUseCase, FindDevProfileByUserIdUseCase findDevProfileByUserIdUseCase) {
        this.saveDevProfileUseCase = saveDevProfileUseCase;
        this.findAllDevProfileUseCase = findAllDevProfileUseCase;
        this.findAllDevProfileWithFilterUseCase = findAllDevProfileWithFilterUseCase;
        this.findDevProfileByIdUseCase = findDevProfileByIdUseCase;
        this.updateDevProfileUseCase = updateDevProfileUseCase;
        this.findDevProfileByUserIdUseCase = findDevProfileByUserIdUseCase;
    }

    public SaveDevProfileUseCase saveDevProfileUseCase() {
        return saveDevProfileUseCase;
    }

    public FindDevProfileByIdUseCase findDevProfileByIdUseCase() {
        return findDevProfileByIdUseCase;
    }

    public FindDevProfileByUserIdUseCase findDevProfileByUserIdUseCase() {
        return findDevProfileByUserIdUseCase;
    }

    public FindAllDevProfileUseCase findAllDevProfileUseCase(){
        return findAllDevProfileUseCase;
    }

    public FindAllDevProfileWithFilterUseCase findAllDevProfileWithFilterUseCase() {
        return findAllDevProfileWithFilterUseCase;
    }

    public UpdateDevProfileUseCase updateDevProfileUseCase(){
        return updateDevProfileUseCase;
    }

}
