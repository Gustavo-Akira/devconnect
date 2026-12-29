package br.com.gustavoakira.devconnect.application.usecases.devprofile;

import br.com.gustavoakira.devconnect.adapters.outbound.exceptions.EntityNotFoundException;
import br.com.gustavoakira.devconnect.application.domain.DevProfile;
import br.com.gustavoakira.devconnect.application.domain.exceptions.BusinessException;

public interface FindDevProfileByUserIdUseCase {
    DevProfile execute(Long userId) throws EntityNotFoundException, BusinessException;
}
