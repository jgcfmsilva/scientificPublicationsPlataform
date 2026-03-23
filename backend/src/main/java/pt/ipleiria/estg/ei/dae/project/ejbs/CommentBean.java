package pt.ipleiria.estg.ei.dae.project.ejbs;

import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import pt.ipleiria.estg.ei.dae.project.entities.Comment;
import pt.ipleiria.estg.ei.dae.project.entities.Publication;
import pt.ipleiria.estg.ei.dae.project.entities.User;
import pt.ipleiria.estg.ei.dae.project.enums.CommentTypeEnum;

import java.time.LocalDateTime;
import java.util.logging.Logger;

@Stateless
public class CommentBean {

    private static final Logger logger = Logger.getLogger(CommentBean.class.getName());

    @PersistenceContext
    private EntityManager em;

    @EJB private ChangeLogBean changeLogBean;
    @EJB private NotificationBean notificationBean;

    @Transactional
    public Comment create(User author, Publication publication, String content, CommentTypeEnum type) {
        if (author == null || publication == null)
            throw new IllegalArgumentException("Author and publication are required.");

        Comment comment = new Comment(author, publication, content, type);
        em.persist(comment);

        changeLogBean.create(publication, author, "[]",
                "Comentário criado: \"" + content + "\"", "CREATE");
        notificationBean.notifyTagSubscribers(publication);

        logger.info("Created comment by user '" + author.getUsername() + "' on publication ID " + publication.getId());
        return comment;
    }

    @Transactional
    public Comment setVisibility(Long commentId, boolean visible, User actor) {
        Comment comment = em.find(Comment.class, commentId);
        if (comment == null)
            throw new EntityNotFoundException("Comment not found.");

        boolean oldVisible = comment.isVisible();
        comment.setVisible(visible);
        em.merge(comment);

        String fieldsJson = String.format(
                "[{\"field\":\"visible\",\"oldValue\":\"%s\",\"newValue\":\"%s\"}]",
                oldVisible, visible
        );
        changeLogBean.create(comment.getPublication(), actor, fieldsJson,
                visible ? "Comentário visível" : "Comentário ocultado", "UPDATE");
        return comment;
    }

    @Transactional
    public void delete(Long commentId) {
        Comment comment = em.find(Comment.class, commentId);
        if (comment == null)
            throw new EntityNotFoundException("Comment not found.");

        comment.setDeletedAt(LocalDateTime.now());
        comment.setVisible(false);
        em.merge(comment);

        changeLogBean.create(comment.getPublication(), comment.getAuthor(), "[]",
                "Comentário eliminado", "DELETE");
    }
}


