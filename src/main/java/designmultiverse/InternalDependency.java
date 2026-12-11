package designmultiverse;

/**
 *
 * @author leningzi
 */
public class InternalDependency extends SliceElement {
    private Artifact source;
    private Artifact target;
    private String type; // possible values: "USES", "EXTENDS", "IMPLEMENTS"
    private String name; // just for USES because EXTENDS and IMPLEMENTS are unique and don't need a name to identify them

    public InternalDependency(Artifact source, Artifact target, String type, String name) {
        this.source = source;
        this.target = target;
        this.type = type;
        this.name = name;
    }

    public Artifact getSource() {
        return source;
    }

    public Artifact getTarget() {
        return target;
    }

    public String getType() {
        return type;
    }

    public String getName() {
        return name;
    }
}
