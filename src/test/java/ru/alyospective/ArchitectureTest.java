package ru.alyospective;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import jakarta.persistence.Entity;
import org.springframework.context.event.EventListener;
import org.springframework.data.repository.Repository;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.bind.annotation.RestController;
import ru.alyospective.common.event.DomainEvent;

@AnalyzeClasses(packages = "ru.alyospective", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    private static final String CONTROLLER = "ru.alyospective.*.controller..";
    private static final String SERVICE = "ru.alyospective.*.service..";
    private static final String MODEL = "ru.alyospective.*.model..";
    private static final String REPOSITORY = "ru.alyospective.*.repository..";

    private static final String API = "ru.alyospective.*.api..";
    private static final String EVENT = "ru.alyospective.*.event..";

    private static final String COMMON = "ru.alyospective.common..";

    @ArchTest
    static final ArchRule layersInsideModules =
            layeredArchitecture()
                    .consideringOnlyDependenciesInLayers()
                    .optionalLayer("Controller")
                    .definedBy(CONTROLLER)
                    .optionalLayer("Service")
                    .definedBy(SERVICE)
                    .optionalLayer("Model")
                    .definedBy(MODEL)
                    .optionalLayer("Repository")
                    .definedBy(REPOSITORY)
                    .whereLayer("Controller")
                    .mayNotBeAccessedByAnyLayer()
                    .whereLayer("Service")
                    .mayOnlyBeAccessedByLayers("Controller")
                    .whereLayer("Repository")
                    .mayOnlyBeAccessedByLayers("Service")
                    .whereLayer("Model")
                    .mayOnlyBeAccessedByLayers("Controller", "Service", "Repository");

    @ArchTest
    static final ArchRule controllersOnlyInControllerPackage =
            classes()
                    .that()
                    .areAnnotatedWith(RestController.class)
                    .or()
                    .areAnnotatedWith(Controller.class)
                    .or()
                    .haveSimpleNameEndingWith("Controller")
                    .should()
                    .resideInAnyPackage(CONTROLLER)
                    .allowEmptyShould(true);

    @ArchTest
    static final ArchRule entitiesOnlyInModel =
            classes()
                    .that()
                    .areAnnotatedWith(Entity.class)
                    .should()
                    .resideInAPackage(MODEL)
                    .allowEmptyShould(true);

    @ArchTest
    static final ArchRule springDataRepositoriesOnlyInRepository =
            classes()
                    .that()
                    .areAssignableTo(Repository.class)
                    .should()
                    .resideInAPackage(REPOSITORY)
                    .allowEmptyShould(true);

    @ArchTest
    static final ArchRule apiAndEventsDoNotExposeEntitiesOrRepositories =
            noClasses()
                    .that()
                    .resideInAnyPackage(API, EVENT)
                    .should()
                    .dependOnClassesThat()
                    .areAnnotatedWith(Entity.class)
                    .orShould()
                    .dependOnClassesThat()
                    .resideInAPackage(REPOSITORY);

    @ArchTest
    static final ArchRule eventsAreRecordsInEventPackage =
            classes()
                    .that()
                    .areAssignableTo(DomainEvent.class)
                    .and()
                    .areNotInterfaces()
                    .should()
                    .resideInAPackage(EVENT)
                    .andShould()
                    .beRecords()
                    .allowEmptyShould(true);

    @ArchTest
    static final ArchRule onlyApplicationModuleListener =
            noMethods().should().beAnnotatedWith(EventListener.class);

    @ArchTest
    static final ArchRule noPlainTransactionalEventListener =
            noMethods().should().beAnnotatedWith(TransactionalEventListener.class);

    @ArchTest
    static final ArchRule commonHasNoEntitiesOrRepositories =
            classes()
                    .that()
                    .resideInAnyPackage(COMMON)
                    .should()
                    .notBeAnnotatedWith(Entity.class)
                    .andShould()
                    .notBeAssignableTo(Repository.class);
}
