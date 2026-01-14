public class Vehicle implements Runnable {

    private final String id;
    private volatile int mileage;
    private volatile int fuel;
    private final int fuelConsumptionPerKm;
    private volatile VehicleStatus status;
    private volatile boolean paused = false;
    private volatile boolean stopped = false;
    private final Highway highway;

    public Vehicle(String id, int initialFuel, int fuelConsumptionPerKm, Highway highway) {
        this.id = id;
        this.mileage = 0;
        this.fuel = initialFuel;
        this.fuelConsumptionPerKm = fuelConsumptionPerKm;
        this.highway = highway;
        this.status = VehicleStatus.PAUSED;
    }

    @Override
    public void run() {
        while (!stopped) {
            if (paused) {
                status = VehicleStatus.PAUSED;
                sleepQuietly(200);
                continue;
            }

            // Out of fuel, wait until refueled
            if (fuel <= 0) {
                status = VehicleStatus.OUT_OF_FUEL;
                sleepQuietly(200);
                continue;
            }

            status = VehicleStatus.RUNNING;

            // Simulate one km travelled
            mileage += 1;
            fuel -= fuelConsumptionPerKm;

            // Update shared highway counter (with or without sync)
            highway.incrementDistance();

            // Sleep ~1 second to simulate time
            sleepQuietly(1000);
        }

        status = VehicleStatus.STOPPED;
    }

    private void sleepQuietly(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // Control methods

    public void pauseVehicle() {
        this.paused = true;
    }

    public void resumeVehicle() {
        if (!stopped) {
            this.paused = false;
        }
    }

    public void stopVehicle() {
        this.stopped = true;
    }

    public void refuel(int amount) {
        if (amount > 0) {
            this.fuel += amount;
        }
    }

    // Getters

    public String getId() {
        return id;
    }

    public int getMileage() {
        return mileage;
    }

    public int getFuel() {
        return fuel;
    }

    public VehicleStatus getStatus() {
        return status;
    }
}

// default-access enum, same package (no package statement needed)
enum VehicleStatus {
    RUNNING,
    PAUSED,
    OUT_OF_FUEL,
    STOPPED
}
