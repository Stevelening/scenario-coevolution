package designmultiverse;

import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author leningzi
 */
public abstract class DesignMultiverse {
    private String name;
    private List<Slice> slices = new ArrayList<>();
    private List<DesignTransition> designTransitions = new ArrayList<>();

    public DesignMultiverse() {}
    
    public DesignMultiverse(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<Slice> getSlices() {
        return slices;
    }

    public void addSlice(Slice slice) {
        this.slices.add(slice);
    }

    public List<DesignTransition> getDesignTransitions() {
        return designTransitions;
    }

    public void addDesignTransition(DesignTransition designTransition) {
        this.designTransitions.add(designTransition);
    }
}
