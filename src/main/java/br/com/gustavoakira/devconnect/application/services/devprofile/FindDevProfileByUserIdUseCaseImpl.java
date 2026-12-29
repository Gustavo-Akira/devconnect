package br.com.gustavoakira.devconnect.application.services.devprofile;

import br.com.gustavoakira.devconnect.adapters.outbound.exceptions.EntityNotFoundException;
import br.com.gustavoakira.devconnect.application.domain.DevProfile;
import br.com.gustavoakira.devconnect.application.domain.exceptions.BusinessException;
import br.com.gustavoakira.devconnect.application.repository.IDevProfileRepository;
import br.com.gustavoakira.devconnect.application.usecases.devprofile.FindDevProfileByUserIdUseCase;
import org.springframework.stereotype.Service;

@Service
public class FindDevProfileByUserIdUseCaseImpl implements FindDevProfileByUserIdUseCase {
    private final IDevProfileRepository repository;

    public FindDevProfileByUserIdUseCaseImpl(IDevProfileRepository repository) {
        this.repository = repository;
    }

    @Override
    public DevProfile execute(Long userId) throws EntityNotFoundException, BusinessException {
        return repository.findByUserId(userId);
    }
}
