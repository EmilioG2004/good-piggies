package oogasalad.model.engine;
import java.util.*;
import oogasalad.model.engine.api.Joint;
import oogasalad.model.engine.api.World;
import oogasalad.model.engine.internal.components.DynamicComponent;
import oogasalad.model.engine.internal.components.GameComponent;

/**
 * Default in-memory {@link World} implementation.
 *
 * <p>Maintains both the full set of registered components and the active subset exposed to the
 * engine/render loop. Lists returned to callers are defensive, unmodifiable snapshots that
 * preserve registration order.
 */
public class WorldImpl implements World {
  private static final int CELL_SIZE = 64; // Default
  private transient Map<Long, List<GameComponent>> spatialGrid = new HashMap<>();
  private transient Map<GameComponent, Long> componentCellMap = new HashMap<>();
  private final List<GameComponent> allComponents;
  private final List<GameComponent> activeComponents;
  private final List<GameComponent> dynamicComponents = new ArrayList<>();
  private final List<Joint> joints;
  private boolean isDynamic(GameComponent component) {return component instanceof DynamicComponent;}
  /**
   * Creates an empty world with no components or joints registered.
   */
  public WorldImpl() {
    this.allComponents = new ArrayList<>();
    this.activeComponents = new ArrayList<>();
    this.joints = new ArrayList<>();
  }

  /** Returns a read-only active components list. */
  @Override
  public List<GameComponent> getComponents() {
    return List.copyOf(activeComponents);
  }
  private long toKey(int x, int y) {
    return (((long) x) << 32) | (y & 0xffffffffL);
  }
  private long getCellKey(GameComponent comp) {
    int cellX = (int) (comp.getX() / CELL_SIZE);
    int cellY = (int) (comp.getY() / CELL_SIZE);
    return toKey(cellX, cellY);
  }
  private void addToGrid(GameComponent comp) {
    long key = getCellKey(comp);
    spatialGrid.computeIfAbsent(key, k -> new ArrayList<>()).add(comp);
    componentCellMap.put(comp, key);
  }
  private void removeFromGrid(GameComponent comp) {
    Long key = componentCellMap.get(comp);
    if (key == null) return;
    List<GameComponent> list = spatialGrid.get(key);
    if (list != null) {
      list.remove(comp);
      if (list.isEmpty()) {spatialGrid.remove(key);}
    }componentCellMap.remove(comp);
  }

public void updateComponentCell(GameComponent comp) {
  long oldKey = componentCellMap.getOrDefault(comp, Long.MIN_VALUE);
  long newKey = getCellKey(comp);
  if (oldKey == newKey) return; // 没跨格，不用动
  removeFromGrid(comp);
  addToGrid(comp);
}

public void updateDynamicComponents() {
  for (GameComponent comp : dynamicComponents) {
    updateComponentCell(comp);
  }
}

  /**
   * gets nearby components within a certain radius of the given object, using spatial hashing for efficiency.
   * @param obj game component to check around
   * @param radius check radius
   * @return all components within the radius, excluding the object itself
   */
  public List<GameComponent> getNearbyComponents(GameComponent obj, double radius) {
    Set<GameComponent> result = new HashSet<>();
    int minCellX = (int) ((obj.getX() - radius) / CELL_SIZE);
    int maxCellX = (int) ((obj.getX() + radius) / CELL_SIZE);
    int minCellY = (int) ((obj.getY() - radius) / CELL_SIZE);
    int maxCellY = (int) ((obj.getY() + radius) / CELL_SIZE);
    for (int x = minCellX; x <= maxCellX; x++) {
      for (int y = minCellY; y <= maxCellY; y++) {
        long key = toKey(x, y);
        List<GameComponent> cellList = spatialGrid.get(key);
        if (cellList != null) {result.addAll(cellList);}
      }
    }result.remove(obj);
  return new ArrayList<>(result);
  }


  /** Returns a read-only snapshot of every registered component. */
  @Override
  public List<GameComponent> getAllComponents() {return List.copyOf(allComponents);}


  /** Returns a read-only snapshot of components whose active flag is currently true. */
  @Override
  public List<GameComponent> getActiveComponents() {return List.copyOf(activeComponents);}


  /** Returns a read-only snapshot of the registered joint list. */
  @Override
  public List<Joint> getJoints() {return List.copyOf(joints);}

  /** Adds the component if absent, then syncs its active membership. */
  @Override
  public void addComponent(GameComponent component) {
    if (!allComponents.contains(component)) {allComponents.add(component);}
    if (component.isActive()) {activateComponent(component);}
  }


  /** Removes the component from both the master and active collections. */
  @Override
  public void removeComponent(GameComponent component) {
    activeComponents.remove(component);
    allComponents.remove(component);
    removeFromGrid(component);
    dynamicComponents.remove(component);
  }


  /** Destroys the component and unregisters it when it is present in the world. */
  @Override
  public void destroyComponent(GameComponent component) {
    if (!allComponents.contains(component)) {return;}
    component.destroy();
    removeComponent(component);
  }


  /** Marks a registered component active and syncs it into the active collection. */
  @Override
  public void activateComponent(GameComponent component) {
    if (activeComponents.contains(component)) return;
    if (!allComponents.contains(component)) {return;}
    component.activate();
    activeComponents.add(component);
    addToGrid(component);
    if (isDynamic(component) && !dynamicComponents.contains(component)) {dynamicComponents.add(component);}
  }


  /** Marks a registered component inactive and removes it from the active collection. */
  @Override
  public void deactivateComponent(GameComponent component) {
    if (!allComponents.contains(component)) return;
    if (!activeComponents.contains(component)) return;
    component.deactivate();
    activeComponents.remove(component);
    removeFromGrid(component);
    dynamicComponents.remove(component);
  }


  /** Activates every registered component and rebuilds active membership accordingly. */
  @Override
  public void activateAll() {
    for (GameComponent component : new ArrayList<>(allComponents)) {
      activateComponent(component);
    }
  }


  /** Deactivates every component and clears the active collection. */
  @Override
  public void deactivateAll() {
    for (GameComponent component : new ArrayList<>(allComponents)) {component.deactivate();}
    activeComponents.clear();
  }


  /** Removes every component and joint from the world. */
  @Override
  public void clear() {
    activeComponents.clear();
    allComponents.clear();
    joints.clear();
    spatialGrid.clear();
  }


  /** Adds the joint if it is not already registered. */
  @Override
  public void addJoint(Joint joint) {
    if (!joints.contains(joint)) {joints.add(joint);}
  }

  /** Removes the joint if it is currently registered. */
  @Override
  public void removeJoint(Joint joint) {joints.remove(joint);}
}
