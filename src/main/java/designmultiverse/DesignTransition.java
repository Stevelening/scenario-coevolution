package designmultiverse;

import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author leningzi
 */
public class DesignTransition {
    private Slice source;
    private Slice target;
    private List<EvolutionLink> evolutionLinks = new ArrayList<>();

    public DesignTransition(Slice source, Slice target) {
        this.source = source;
        this.target = target;
    }

    public DesignTransition(Slice source, Slice target, List<EvolutionLink> evolutionLinks) {
        this.source = source;
        this.target = target;
        this.evolutionLinks = evolutionLinks;
    }

    public Slice getSource() {
        return source;
    }

    public Slice getTarget() {
        return target;
    }

    public List<EvolutionLink> getEvolutionLinks() {
        return evolutionLinks;
    }
}