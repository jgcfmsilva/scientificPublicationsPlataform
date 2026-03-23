    
# Scientific Publications Platform

## O que é este projeto

A **Scientific Publications Platform** é uma plataforma web para gestão, submissão, validação e consulta de publicações científicas. O sistema foi pensado para suportar um fluxo completo desde a criação de uma publicação até à sua aprovação, disponibilização e interação por parte dos utilizadores.

Além da gestão documental, a plataforma integra funcionalidades de apoio à análise de conteúdo, categorização por áreas científicas e tags, registo de atividade, comentários, classificações e apoio por inteligência artificial.

## Objetivo da plataforma

O objetivo principal é centralizar a gestão de publicações científicas num único sistema, permitindo:

- submeter publicações em diferentes formatos;
- validar e moderar conteúdos antes da sua disponibilização;
- organizar publicações por áreas científicas e tags;
- acompanhar o processo de aprovação de cada submissão;
- permitir interação dos utilizadores através de comentários e classificações;
- gerar resumos e análises automáticas com apoio de IA;
- manter rastreabilidade sobre ações realizadas na plataforma.

## Arquitetura geral

O projeto está organizado em dois blocos principais:

- **Frontend**: interface web onde os utilizadores autenticam, consultam publicações, gerem perfil, acompanham processos e interagem com o sistema.
- **Backend**: API responsável pela lógica de negócio, autenticação, autorização, persistência de dados, processamento de publicações e integração com serviços externos.

Existem ainda serviços de suporte que completam a solução, como base de dados, envio de emails, extração de texto e processamento com modelos de IA.

## Componentes do sistema

### Frontend

O frontend foi desenvolvido com **Nuxt 3** e organiza a experiência do utilizador na plataforma.

As suas responsabilidades principais são:

- autenticação e gestão de sessão;
- navegação por publicações, tags e processos;
- criação e submissão de novas publicações;
- consulta de detalhes, comentários, classificações e histórico;
- gestão de perfil e segurança da conta;
- apresentação de áreas administrativas e de moderação conforme o papel do utilizador.

#### Áreas funcionais do frontend

- **Autenticação**: login, recuperação de password e redefinição de credenciais.
- **Publicações**: listagem, pesquisa, filtros, criação, submissão, upload e visualização detalhada.
- **Processos**: acompanhamento do estado de aprovação ou rejeição de publicações.
- **Tags**: consulta, exploração e subscrição de temas de interesse.
- **Perfil e segurança**: dados da conta, palavra-passe e preferências associadas ao utilizador.
- **Atividade**: histórico pessoal e, para administração, monitorização global das ações realizadas no sistema.
- **Moderação e gestão**: zonas reservadas a perfis com permissões elevadas para gerir comentários, tags e processos.

### Backend

O backend foi desenvolvido em **Jakarta EE**, com deploy em **WildFly**, e expõe uma API REST que suporta toda a lógica do sistema.

As suas responsabilidades principais são:

- autenticar utilizadores e emitir tokens JWT;
- aplicar regras de autorização por perfil;
- gerir utilizadores, publicações, tags, classificações e comentários;
- controlar o ciclo de vida dos processos de publicação;
- persistir dados em base de dados relacional;
- registar atividade dos utilizadores;
- integrar serviços de email, extração de texto e IA.

#### Módulos principais do backend

- **AuthService**: autenticação, validação de token, criação de utilizadores por administradores e recuperação de password.
- **UserService**: gestão de utilizadores, perfil atual, atividade e tags seguidas.
- **PublicationService**: criação, upload, consulta, filtragem e acesso aos ficheiros das publicações.
- **PublicationProcessService**: gestão dos processos de aprovação, rejeição e acompanhamento do estado de submissão.
- **TagService**: gestão de tags, pesquisa, visibilidade, associação a publicações e subscrições.
- **CommentService**: comentários sobre publicações, com controlo de visibilidade e permissões.
- **RatingService**: classificações atribuídas às publicações e cálculo da avaliação dos conteúdos.
- **AIService**: resumo automático, análise crítica e extração de texto a partir de ficheiros.
- **ChangeLogService**: registo de alterações relevantes efetuadas sobre conteúdos e entidades.
- **ScientificAreaService**: organização das publicações por área científica.
- **RoleService**: gestão da informação associada a papéis e permissões.

## Entidades principais do domínio

O modelo de dados está centrado nas seguintes entidades:

- **User**: representa os utilizadores da plataforma e respetivo papel no sistema.
- **Role**: define o perfil de acesso e as permissões disponíveis.
- **Publication**: representa a publicação científica e os seus metadados.
- **PublicationProcess**: acompanha o fluxo de aprovação de cada publicação.
- **ScientificArea**: classifica publicações por área científica.
- **Tag**: categoriza conteúdos por tema e suporta subscrições.
- **Comment**: permite discussão e feedback sobre publicações.
- **Rating**: guarda a avaliação atribuída pelos utilizadores.
- **ChangeLog**: mantém histórico de alterações relevantes.
- **UserActivity**: regista ações e interações dos utilizadores no sistema.

## Perfis de utilizador

O sistema distingue diferentes níveis de acesso:

- **Colaborador**: cria publicações, acompanha os seus processos e interage com conteúdos disponíveis.
- **Responsável**: modera conteúdos, gere processos, tags e elementos com visibilidade mais sensível.
- **Administrador**: tem controlo global sobre utilizadores, atividade, gestão e configuração operacional da plataforma.

## Serviços de suporte

Para além do frontend e backend, o projeto depende de vários serviços auxiliares:

- **PostgreSQL**: armazenamento persistente da informação da aplicação.
- **Mailpit**: receção e inspeção de emails enviados pela plataforma, útil em desenvolvimento.
- **Ollama**: execução local do modelo usado para geração de resumos e análises.
- **Apache Tika**: extração de texto a partir de ficheiros submetidos.

## Funcionalidades com IA

A componente de inteligência artificial é usada para apoiar o tratamento de publicações, nomeadamente:

- geração automática de resumos;
- análise crítica de conteúdos;
- extração de texto de PDFs;
- apoio à categorização de informação submetida.

Isto permite acelerar a leitura inicial de documentos e enriquecer a informação disponível para utilizadores e moderadores.

## Comunicação entre componentes

O funcionamento global segue um fluxo simples:

1. O utilizador interage com o frontend.
2. O frontend comunica com a API do backend.
3. O backend valida autenticação e permissões.
4. A lógica de negócio consulta ou altera dados na base de dados.
5. Quando necessário, o backend comunica com Tika, Ollama e o serviço de email.
6. O resultado regressa ao frontend para apresentação ao utilizador.

## Documentação técnica e arranque

Este `README.md` descreve o projeto e os seus componentes.

As instruções de instalação, arranque dos serviços e detalhes operacionais estão no ficheiro [`setUp.md`](/Users/jorgesilva/projects/scientificPublicationsPlatform/setUp.md).
