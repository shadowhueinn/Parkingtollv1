public class ParkingSlot {
    private int id;
    private int slotNumber;
    private boolean isOccupied;

    public ParkingSlot(int id, int slotNumber, boolean isOccupied) {
        this.id = id;
        this.slotNumber = slotNumber;
        this.isOccupied = isOccupied;
    }

    public int getId() { return id; }
    public int getSlotNumber() { return slotNumber; }
    public boolean isOccupied() { return isOccupied; }
    public void setOccupied(boolean occupied) { this.isOccupied = occupied; }
}
