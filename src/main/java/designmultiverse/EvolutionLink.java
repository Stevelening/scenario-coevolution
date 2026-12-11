package designmultiverse;

/**
 *
 * @author leningzi
 */
public class EvolutionLink {
    private SliceElement source;
    private SliceElement target;

    public EvolutionLink(SliceElement source, SliceElement target) {
        this.source = source;
        this.target = target;
    }

    public SliceElement getSource() {
        return source;
    }

    public SliceElement getTarget() {
        return target;
    }
}
