package pt.ipleiria.estg.ei.dae.project.enums;

public enum CommentTypeEnum {
    LIKE,       
    DISLIKE,    
    NEUTRAL;    

    public static CommentTypeEnum fromString(String value) {
        if (value == null) return NEUTRAL;
        try {
            return CommentTypeEnum.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            return NEUTRAL;
        }
    }
}
