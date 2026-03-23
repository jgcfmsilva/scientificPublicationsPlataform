package pt.ipleiria.estg.ei.dae.project.ejbs;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.inject.Inject;
import pt.ipleiria.estg.ei.dae.project.entities.Role;
import pt.ipleiria.estg.ei.dae.project.entities.Tag;
import pt.ipleiria.estg.ei.dae.project.entities.User;
import pt.ipleiria.estg.ei.dae.project.entities.Feature;
import pt.ipleiria.estg.ei.dae.project.entities.Publication;
import pt.ipleiria.estg.ei.dae.project.entities.Comment;
import pt.ipleiria.estg.ei.dae.project.enums.CommentTypeEnum;
import pt.ipleiria.estg.ei.dae.project.enums.ProcessStatus;
import pt.ipleiria.estg.ei.dae.project.enums.PublicationStatus;
import pt.ipleiria.estg.ei.dae.project.enums.RoleEnum;
import pt.ipleiria.estg.ei.dae.project.dtos.PublicationUpdateRequestDTO;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

@Singleton
@Startup
public class ConfigBean {

    private static final Logger logger = Logger.getLogger(ConfigBean.class.getName());

    @Inject
    private UserBean userBean;

    @Inject
    private FeatureBean featureBean;

    @Inject
    private RoleBean roleBean;

    @Inject
    private TagBean tagBean;

    @Inject
    private ScientificAreaBean scientificAreaBean;

    @Inject
    private PublicationBean publicationBean;

    @Inject
    private PublicationProcessBean publicationProcessBean;

    @Inject
    private CommentBean commentBean;

    @Inject
    private NotificationBean notificationBean;

    @Inject
    private UserActivityBean userActivityBean;

    @PostConstruct
    public void populateDB() {
        logger.info("Populating database with initial data...");

        List<User> existingUsers = userBean.getAll();
        if (!existingUsers.isEmpty()) {
            ensureSeedAvatarsByName();
            seedUserActivitiesIfEmpty(existingUsers);
            logger.info("Database already populated. Skipping initial data creation.");
            return;
        }

        try {
            // ========================
            // Criar Features
            // ========================
            featureBean.create("UPLOAD_PUBLICACAO", "Fazer upload de uma publicação (PDF ou ZIP)");
            featureBean.create("CORRIGIR_INFO", "Corrigir informação gerada automaticamente (ex.: resumo por IA)");
            featureBean.create("ATRIBUIR_RATING", "Atribuir rating à publicação");
            featureBean.create("COMENTAR_PUBLICACAO", "Comentar publicações");
            featureBean.create("ASSOCIAR_TAGS", "Associar tags a uma publicação");
            featureBean.create("CONSULTAR_PUBLICACOES_VISIVEIS", "Consultar publicações visíveis para todos");
            featureBean.create("CONSULTAR_PROPRIAS_PUBLICACOES", "Consultar publicações submetidas pelo próprio e histórico");
            featureBean.create("PESQUISAR_PUBLICACOES", "Pesquisar publicações por vários critérios");
            featureBean.create("ORDENAR_LISTAS", "Ordenar listas de publicações");
            featureBean.create("SUBSCREVER_TAG", "Subscrever tags");
            featureBean.create("CONSULTAR_ATIVIDADE", "Consultar histórico de atividade próprio");
            featureBean.create("EDITAR_DADOS_PESSOAIS", "Editar dados pessoais (e-mail)");
            featureBean.create("ALTERAR_PASSWORD", "Alterar palavra-passe");
            featureBean.create("RECUPERAR_PASSWORD", "Recuperar palavra-passe via e-mail");

            featureBean.create("DEFINIR_TAGS", "Definir e remover tags");
            featureBean.create("DESASSOCIAR_TAGS", "Desassociar tags de publicação");
            featureBean.create("GERIR_COMENTARIOS", "Ocultar ou mostrar comentários");
            featureBean.create("GERIR_PUBLICACOES", "Ocultar ou mostrar publicações");
            featureBean.create("CONSULTAR_INFO_OCULTA", "Consultar informação oculta (tags, comentários, publicações)");

            featureBean.create("GERIR_UTILIZADORES", "Criar, editar, remover, ativar/desativar utilizadores");
            featureBean.create("ALTERAR_ROLES", "Alterar roles dos utilizadores");
            featureBean.create("CONSULTAR_ATIVIDADE_TODOS", "Consultar histórico de atividade de qualquer utilizador");

            featureBean.flush();
            logger.info("Features created successfully.");

            // ========================
            // Criar Roles e associar Features
            // ========================
            Role colaborador = roleBean.create(RoleEnum.COLABORADOR, "Colaborador");
            Role responsavel = roleBean.create(RoleEnum.RESPONSAVEL, "Responsável");
            Role adminRole = roleBean.create(RoleEnum.ADMIN, "Administrador");
            logger.info("Roles created successfully.");

            // Colaborador Features
            Set<Feature> colaboradorFeatures = new HashSet<>();
            String[] colFeatures = {
                    "UPLOAD_PUBLICACAO", "CORRIGIR_INFO", "ATRIBUIR_RATING", "COMENTAR_PUBLICACAO",
                    "ASSOCIAR_TAGS", "CONSULTAR_PUBLICACOES_VISIVEIS", "CONSULTAR_PROPRIAS_PUBLICACOES",
                    "PESQUISAR_PUBLICACOES", "ORDENAR_LISTAS", "SUBSCREVER_TAG",
                    "CONSULTAR_ATIVIDADE", "EDITAR_DADOS_PESSOAIS", "ALTERAR_PASSWORD", "RECUPERAR_PASSWORD"
            };
            for (String name : colFeatures) {
                Feature f = featureBean.find(name);
                if (f != null) colaboradorFeatures.add(f);
            }
            colaborador.setFeatures(colaboradorFeatures);
            logger.info("Colaborador features assigned.");

            // Responsável herda Colaborador + novas
            Set<Feature> responsavelFeatures = new HashSet<>(colaboradorFeatures);
            String[] respFeatures = {"DEFINIR_TAGS", "DESASSOCIAR_TAGS", "GERIR_COMENTARIOS", "GERIR_PUBLICACOES", "CONSULTAR_INFO_OCULTA"};
            for (String name : respFeatures) {
                Feature f = featureBean.find(name);
                if (f != null) responsavelFeatures.add(f);
            }
            responsavel.setFeatures(responsavelFeatures);
            logger.info("Responsavel features assigned.");

            // Admin herda Responsável + novas
            Set<Feature> adminFeatures = new HashSet<>(responsavelFeatures);
            String[] adminExtra = {"GERIR_UTILIZADORES", "ALTERAR_ROLES", "CONSULTAR_ATIVIDADE_TODOS"};
            for (String name : adminExtra) {
                Feature f = featureBean.find(name);
                if (f != null) adminFeatures.add(f);
            }
            adminRole.setFeatures(adminFeatures);
            logger.info("Admin features assigned.");

            roleBean.update(colaborador);
            roleBean.update(responsavel);
            roleBean.update(adminRole);
            logger.info("Roles created and linked to features successfully.");

            // ========================
            // Criar utilizadores
            // ========================
            User adminUser = userBean.create(
                    "admin",
                    "admin123",
                    "Admin",
                    "admin@empresa.pt",
                    RoleEnum.ADMIN,
                    true,
                    buildAvatarUrl("admin", "admin.svg"),
                    false
            );
            User joao = userBean.create(
                    "joao",
                    "joao123",
                    "João Silva",
                    "joao@empresa.pt",
                    RoleEnum.COLABORADOR,
                    true,
                    buildAvatarUrl("joao", "joao.svg"),
                    false
            );
            User maria = userBean.create(
                    "maria",
                    "maria123",
                    "Maria Costa",
                    "maria@empresa.pt",
                    RoleEnum.COLABORADOR,
                    true,
                    buildAvatarUrl("maria", "maria.svg"),
                    false
            );
            User ines = userBean.create(
                    "ines",
                    "ines123",
                    "Inês Almeida",
                    "ines@empresa.pt",
                    RoleEnum.RESPONSAVEL,
                    true,
                    buildAvatarUrl("ines", "ines.svg"),
                    false
            );
            User tiago = userBean.create(
                    "tiago",
                    "tiago123",
                    "Tiago Lopes",
                    "tiago@empresa.pt",
                    RoleEnum.COLABORADOR,
                    false,
                    null,
                    false
            );
            User sofia = userBean.create(
                    "sofia",
                    "sofia123",
                    "Sofia Reis",
                    "sofia@empresa.pt",
                    RoleEnum.COLABORADOR,
                    true,
                    null,
                    true
            );
            logger.info("Users created successfully.");

            ensureSeedAvatarsByName();

            userBean.generateResetToken(sofia);
            seedUserActivities(List.of(adminUser, joao, maria, ines, tiago, sofia));


            // ========================
            // Criar tags
            // ========================
            Tag t1 = tagBean.create("Data Science", "Science of analyzing and interpreting complex data.");
            Tag t2 = tagBean.create("Project X", "Internal research project on generative AI.");
            Tag t3 = tagBean.create("Machine Learning", "General tag for machine learning articles.");
            Tag t4 = tagBean.create("Public Dataset", "Collections of open data.");
            Tag tHidden = tagBean.create("Internal Only", "Tag usada para testar visibilidade.");
            Tag tDeprecated = tagBean.create("Deprecated", "Tag descontinuada para cenários de eliminação.");
            if (tHidden != null) {
                tagBean.setVisibility(tHidden.getId(), false);
            }
            if (tDeprecated != null) {
                tagBean.delete(tDeprecated.getId());
            }
            logger.info("Tags created successfully.");

            // ========================
            // Criar areas cientificas
            // ========================
            scientificAreaBean.create("Inteligência Artificial");
            scientificAreaBean.create("Saúde");
            scientificAreaBean.create("Engenharia");
            scientificAreaBean.create("Biologia");
            scientificAreaBean.create("Ciência de Dados");
            logger.info("Scientific areas created successfully.");


            // ========================
            // Subscrever tags
            // ========================
            tagBean.subscribe(joao, t2);
            tagBean.subscribe(maria, t3);
            tagBean.subscribe(ines, t1);
            if (tHidden != null) {
                tagBean.subscribe(adminUser, tHidden);
                tagBean.subscribe(sofia, tHidden);
            }


            // ========================
            // Criar ficheiro pdf teste
            // ========================
            InputStream pdf1 = getClass().getClassLoader().getResourceAsStream("seed/analise-dados.pdf");
            InputStream pdf2 = getClass().getClassLoader().getResourceAsStream("seed/deep-learning-saude.pdf");
            InputStream zip1 = getClass().getClassLoader().getResourceAsStream("seed/relatorio-exemplo.zip");


            // ========================
            // Criar publicações
            // ========================
            Publication p1 = publicationBean.createPublicationFromFile(
                    "Análise de Dados com IA",
                    pdf1,
                    "analise-dados.pdf",
                    "application/pdf",
                    "Ciência de Dados",
                    joao.getUsername(),
                    false
            );

            Publication p2 = publicationBean.createPublicationFromFile(
                    "Modelos de Aprendizagem Profunda em Saúde",
                    pdf2,
                    "deep-learning-saude.pdf",
                    "application/pdf",
                    "Ciência de Dados",
                    maria.getUsername(),
                    false
            );
            Publication pZip = null;
            if (zip1 != null) {
                pZip = publicationBean.createPublicationFromFile(
                        "Relatório Compactado de Engenharia",
                        zip1,
                        "relatorio-exemplo.zip",
                        "application/zip",
                        "Engenharia",
                        joao.getUsername(),
                        false
                );
            }
            Publication pDraft = publicationBean.createPublicationFromText(
                    "Rascunho de Pesquisa",
                    "Texto inicial para revisão interna.",
                    "Ciência de Dados",
                    joao.getUsername(),
                    false
            );
            Publication pArchived = publicationBean.createPublicationFromText(
                    "Estudo Arquivado",
                    "Conteúdo arquivado para referência histórica.",
                    "Biologia",
                    maria.getUsername(),
                    false
            );
            Publication pPending = publicationBean.createPublicationFromText(
                    "Artigo em Revisão",
                    "Submissão aguardando aprovação.",
                    "Saúde",
                    joao.getUsername(),
                    false
            );
            Publication pApproved = publicationBean.createPublicationFromText(
                    "Artigo Aprovado",
                    "Conteúdo aprovado após revisão.",
                    "Engenharia",
                    maria.getUsername(),
                    false
            );
            Publication pRejected = publicationBean.createPublicationFromText(
                    "Artigo Rejeitado",
                    "Conteúdo com inconsistências metodológicas.",
                    "Inteligência Artificial",
                    joao.getUsername(),
                    false
            );
            Publication pCorrected = publicationBean.createPublicationFromText(
                    "Artigo Corrigido",
                    "Conteúdo corrigido após rejeição.",
                    "Engenharia",
                    maria.getUsername(),
                    false
            );
            Publication pDeleted = publicationBean.createPublicationFromText(
                    "Artigo Removido",
                    "Conteúdo removido para simulação de eliminação.",
                    "Saúde",
                    joao.getUsername(),
                    false
            );

            // ========================
            // Associar tags às publicações
            // ========================
            p1.setTags(new HashSet<>(List.of(t1, t2)));
            p2.setTags(new HashSet<>(List.of(t1, t3, t4)));
            pDraft.setTags(new HashSet<>());
            pArchived.setTags(new HashSet<>(List.of(t2)));
            pPending.setTags(new HashSet<>(List.of(t3)));
            pApproved.setTags(new HashSet<>(List.of(t1, t3)));
            pRejected.setTags(new HashSet<>(List.of(t2, t4)));
            pCorrected.setTags(new HashSet<>(List.of(t1, t4)));
            if (tHidden != null) {
                pCorrected.getTags().add(tHidden);
            }
            if (pZip != null) {
                Set<Tag> zipTags = new HashSet<>(List.of(t4));
                if (tHidden != null) {
                    zipTags.add(tHidden);
                }
                pZip.setTags(zipTags);
            }
            logger.info("Publications created successfully.");


            // ========================
            // Ajustar estados e flags de publicações
            // ========================
            updatePublicationAsAdmin(adminUser.getUsername(), pDraft, PublicationStatus.DRAFT, false, null, null);
            updatePublicationAsAdmin(adminUser.getUsername(), pArchived, PublicationStatus.ARCHIVED, false, null, false);


            // ========================
            // Criar processos de revisão
            // ========================
            publicationProcessBean.createForPublication(pPending, joao);

            var approvedProcess = publicationProcessBean.createForPublication(pApproved, maria);
            publicationProcessBean.resolveProcess(
                    approvedProcess.getId(),
                    ProcessStatus.APPROVED,
                    ines,
                    null,
                    "Aprovado para publicação."
            );

            var rejectedProcess = publicationProcessBean.createForPublication(pRejected, joao);
            publicationProcessBean.resolveProcess(
                    rejectedProcess.getId(),
                    ProcessStatus.REJECTED,
                    ines,
                    "Falta de evidências.",
                    "Rever metodologia e referências."
            );

            var correctedProcess = publicationProcessBean.createForPublication(pCorrected, maria);
            publicationProcessBean.resolveProcess(
                    correctedProcess.getId(),
                    ProcessStatus.REJECTED,
                    ines,
                    "Necessita revisão.",
                    "Aguardar correções e nova submissão."
            );
            publicationProcessBean.createForPublication(pCorrected, maria);

            updatePublicationAsAdmin(adminUser.getUsername(), pApproved, null, true, false, null);

            publicationBean.deletePublication(pDeleted.getId(), adminUser.getUsername());


            // ========================
            // Adicionar ratings e comentários
            // ========================
            publicationBean.addRating(p1.getId(), joao, 4);
            publicationBean.addRating(p1.getId(), maria, 5);
            publicationBean.addRating(p2.getId(), ines, 3);
            publicationBean.addRating(p1.getId(), adminUser, 1);
            publicationBean.addRating(p2.getId(), maria, 2);
            logger.info("Ratings added successfully.");

            publicationBean.addComment(p1.getId(), joao, "Excelente artigo, muito útil para o projeto X!");
            publicationBean.addComment(p2.getId(), maria, "Interessante aplicação em contexto médico.");
            publicationBean.addComment(p2.getId(), ines, "Precisamos validar os dados apresentados.");
            Comment c1 = commentBean.create(joao, pApproved, "Obrigado pela revisão.", CommentTypeEnum.NEUTRAL);
            commentBean.create(maria, pApproved, "Ótimo trabalho.", CommentTypeEnum.LIKE);
            Comment c3 = commentBean.create(ines, pApproved, "Precisa de ajustes.", CommentTypeEnum.DISLIKE);
            commentBean.setVisibility(c3.getId(), false, adminUser);
            commentBean.delete(c1.getId());
            logger.info("Comments added successfully.");


            // ========================
            // Enviar notificações
            // ========================
            notificationBean.sendNotification(
                    t2,
                    "Nova publicação associada à tag Projeto X",
                    "A publicação 'Análise de Dados com IA' foi associada à tag Projeto X."
            );

            logger.info("Initial notifications simulated successfully.");
            logger.info("Database successfully populated with the initial scenario.");
        } catch (Exception e) {
            logger.severe("Error populating database: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void updatePublicationAsAdmin(
            String username,
            Publication publication,
            PublicationStatus status,
            Boolean visible,
            Boolean showComments,
            Boolean showTags
    ) {
        if (publication == null) {
            return;
        }
        PublicationUpdateRequestDTO req = new PublicationUpdateRequestDTO();
        if (status != null) req.setStatus(status);
        if (visible != null) req.setVisible(visible);
        if (showComments != null) req.setShowComments(showComments);
        if (showTags != null) req.setShowTags(showTags);
        if (req.getStatus() == null && req.getVisible() == null
                && req.getShowComments() == null && req.getShowTags() == null) {
            return;
        }
        publicationBean.updatePublication(publication.getId(), username, RoleEnum.ADMIN, req);
    }

    private void seedUserActivitiesIfEmpty(List<User> users) {
        if (userActivityBean.countAll() > 0) {
            return;
        }
        seedUserActivities(users);
    }

    private void seedUserActivities(List<User> users) {
        if (users == null || users.isEmpty()) {
            return;
        }
        String[] actions = {
                "Login",
                "mudou de password",
                "subscreveu uma tag",
                "criou uma publicacao",
                "editou uma publicacao",
                "eliminou uma publicacao"
        };
        LocalDateTime now = LocalDateTime.now();
        for (int i = 0; i < users.size(); i++) {
            User user = users.get(i);
            for (int j = 0; j < 3; j++) {
                String action = actions[(i + j) % actions.length];
                LocalDateTime when = now.minusDays((i * 3L) + j + 1).minusHours(j * 2L);
                userActivityBean.create(user, action, when);
            }
        }
    }

    private void ensureSeedAvatarsByName() {
        ensureSeedAvatar("admin");
        ensureSeedAvatar("joao");
        ensureSeedAvatar("maria");
        ensureSeedAvatar("ines");
    }

    private void ensureSeedAvatar(String username) {
        if (username == null || username.isBlank()) {
            return;
        }
        User user = userBean.findByUsername(username);
        if (user == null) {
            return;
        }
        String fileName = resolveSeedAvatarFile(user.getUsername());
        if (fileName == null) {
            return;
        }
        String avatarUrl = buildAvatarUrl(user.getUsername(), fileName);
        if (user.getAvatarUrl() == null || user.getAvatarUrl().isBlank()
                || !user.getAvatarUrl().endsWith("/avatar/" + fileName)) {
            userBean.updateAvatar(user.getId(), avatarUrl);
        }
    }

    private String resolveSeedAvatarFile(String username) {
        if (username == null || username.isBlank()) {
            return null;
        }
        String normalized = username.trim().toLowerCase();
        return switch (normalized) {
            case "admin" -> "admin.svg";
            case "joao" -> "joao.svg";
            case "maria" -> "maria.svg";
            case "ines" -> "ines.svg";
            default -> null;
        };
    }

    private String buildAvatarUrl(String username, String fileName) {
        String baseUrl = resolveApiBaseUrl();
        return baseUrl + "/users/" + username + "/avatar/" + fileName;
    }

    private String resolveApiBaseUrl() {
        String env = System.getenv("PUBLIC_API_BASE_URL");
        if (env != null && !env.isBlank()) {
            return env;
        }
        String appName = System.getenv("APPLICATION_NAME");
        if (appName == null || appName.isBlank()) {
            appName = "dae_project";
        }
        return "http://localhost:8080/" + appName + "/api";
    }
}
