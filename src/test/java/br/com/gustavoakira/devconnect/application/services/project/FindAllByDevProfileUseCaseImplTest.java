package br.com.gustavoakira.devconnect.application.services.project;

import br.com.gustavoakira.devconnect.adapters.outbound.exceptions.EntityNotFoundException;
import br.com.gustavoakira.devconnect.application.domain.DevProfile;
import br.com.gustavoakira.devconnect.application.domain.Project;
import br.com.gustavoakira.devconnect.application.domain.exceptions.BusinessException;
import br.com.gustavoakira.devconnect.application.domain.value_object.Address;
import br.com.gustavoakira.devconnect.application.repository.IDevProfileRepository;
import br.com.gustavoakira.devconnect.application.repository.IProjectRepository;
import br.com.gustavoakira.devconnect.application.shared.PaginatedResult;
import br.com.gustavoakira.devconnect.application.usecases.project.response.ProjectResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class FindAllByDevProfileUseCaseImplTest {

    @InjectMocks
    private FindAllByDevProfileUseCaseImpl useCase;

    @Mock
    private IProjectRepository repository;

    @Mock
    private IDevProfileRepository devProfileRepository;

    @Nested
    class NoProjects{
        @BeforeEach
        void setup() throws BusinessException {
            Mockito.when(repository.findAllProjectByDevId(1L, 0,5)).thenReturn(new PaginatedResult<>(Collections.emptyList(), 0, 5, 0));
        }

        @Test
        void shouldNotLoadOwnerWhenPageIsEmpty() throws Exception {
            final var result = useCase.execute(1L, 5, 0);

            assertTrue(result.getContent().isEmpty());
            assertEquals(0, result.getTotalElements());
            Mockito.verifyNoInteractions(devProfileRepository);
        }
    }

    @Nested
    class AllProjectsAreValid{
        @BeforeEach
        void setup() throws BusinessException, EntityNotFoundException {

            final DevProfile profile = new DevProfile(1L, 10L,"João Silva", "Desenvolvedor backend com 10 anos de experiência.", new Address("Rua A", "Cidade X", "Estado Y", "BR", "12345-678"), "https://github.com/joaosilva", "https://linkedin.com/in/joaosilva",new ArrayList<>());
            final var projects = List.of(
                    new Project(1L, "Primeiro projeto", "Descrição do primeiro projeto", "https://github.com", 1L),
                    new Project(2L, "Segundo projeto", "Descrição do segundo projeto", "https://github.com", 1L)
            );
            Mockito.when(repository.findAllProjectByDevId(1L, 0, 5))
                    .thenReturn(new PaginatedResult<>(projects, 0, 5, 2));
            Mockito.when(devProfileRepository.findById(1L)).thenReturn(profile);
        }

        @Test
        void shouldLoadOneOwnerAndPreserveAllProjects() throws Exception {
            final var result = useCase.execute(1L, 5, 0);

            assertEquals(List.of(1L, 2L), result.getContent().stream().map(ProjectResponse::getId).toList());
            assertTrue(result.getContent().stream().allMatch(project -> Long.valueOf(1L).equals(project.getOwnerId())
                    && "João Silva".equals(project.getOwnerName())));
            assertEquals(0, result.getPage());
            assertEquals(5, result.getSize());
            assertEquals(2, result.getTotalElements());
            Mockito.verify(devProfileRepository).findById(1L);
        }
    }
    @Nested
    class OwnerIsNotValid{
        @BeforeEach
        void setup() throws BusinessException, EntityNotFoundException {

            Mockito.when(repository.findAllProjectByDevId(1L, 0,5)).thenReturn(new PaginatedResult<>(List.of(new Project(1L,"sfdsasfdfds","dsasdfdsadsf","https://github.com",1L)),0,1,1));
            Mockito.when(devProfileRepository.findById(1L)).thenThrow(BusinessException.class);
        }

        @Test
        void shouldReturnPaginatedResultWithProjects(){
            assertThrows(BusinessException.class,()->useCase.execute(1L,5,0));
        }
    }

    @Nested
    class AnyOrAllProjectInvalid{
        @BeforeEach
        void setup() throws BusinessException {
            Mockito.when(repository.findAllProjectByDevId(Mockito.anyLong(),Mockito.anyInt(),Mockito.anyInt())).thenThrow(BusinessException.class);
        }

        @Test
        void shouldThrowBusinessException(){
            assertThrows(BusinessException.class, ()-> useCase.execute(1L,1,1));
        }
    }
}