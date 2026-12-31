package com.mismotomos.aicraft.runtime;

import net.neoforged.neoforge.energy.IEnergyStorage;

/** Read-only, fail-closed view of a live NeoForge Item EnergyStorage capability. */
public final class Stage1EnergySnapshot {
    public enum State { CHARGED, EMPTY, NO_CAPABILITY, UNKNOWN }

    public record Snapshot(
            State state, int stored, int capacity,
            boolean canReceive, boolean canExtract, String reason) {
        public Snapshot {
            reason = reason == null ? "" : reason;
        }

        public boolean hasReadableCapacity() {
            return state == State.CHARGED || state == State.EMPTY;
        }
    }

    private Stage1EnergySnapshot() {
    }

    public static Snapshot inspect(IEnergyStorage storage) {
        if (storage == null) {
            return new Snapshot(State.NO_CAPABILITY, 0, 0, false, false,
                    "No NeoForge EnergyStorage capability is attached to this ItemStack.");
        }
        try {
            int stored = storage.getEnergyStored();
            int capacity = storage.getMaxEnergyStored();
            boolean canReceive = storage.canReceive();
            boolean canExtract = storage.canExtract();
            if (capacity <= 0) {
                return new Snapshot(State.UNKNOWN, stored, capacity, canReceive, canExtract,
                        "EnergyStorage exists but reports a non-positive capacity.");
            }
            if (stored < 0 || stored > capacity) {
                return new Snapshot(State.UNKNOWN, stored, capacity, canReceive, canExtract,
                        "EnergyStorage stored value is outside its reported capacity; refusing to clamp it.");
            }
            return new Snapshot(stored == 0 ? State.EMPTY : State.CHARGED,
                    stored, capacity, canReceive, canExtract, "");
        } catch (RuntimeException error) {
            return new Snapshot(State.UNKNOWN, 0, 0, false, false,
                    "EnergyStorage getter failed: " + error.getClass().getSimpleName());
        }
    }

    public static boolean selfTest() {
        Snapshot absent = inspect(null);
        Snapshot empty = inspect(fixed(0, 1_200, true, true));
        Snapshot charged = inspect(fixed(735, 1_200, true, false));
        Snapshot aboveCapacity = inspect(fixed(1_201, 1_200, true, true));
        Snapshot negative = inspect(fixed(-1, 1_200, true, true));
        Snapshot zeroCapacity = inspect(fixed(0, 0, false, false));
        Snapshot unreadable = inspect(unreadable());
        return absent.state() == State.NO_CAPABILITY
                && empty.state() == State.EMPTY && empty.stored() == 0 && empty.capacity() == 1_200
                && empty.canReceive() && empty.canExtract()
                && charged.state() == State.CHARGED && charged.stored() == 735 && charged.capacity() == 1_200
                && charged.canReceive() && !charged.canExtract()
                && aboveCapacity.state() == State.UNKNOWN
                && negative.state() == State.UNKNOWN
                && zeroCapacity.state() == State.UNKNOWN
                && unreadable.state() == State.UNKNOWN;
    }

    private static IEnergyStorage fixed(int stored, int capacity, boolean canReceive, boolean canExtract) {
        return new IEnergyStorage() {
            @Override public int receiveEnergy(int maxReceive, boolean simulate) { return 0; }
            @Override public int extractEnergy(int maxExtract, boolean simulate) { return 0; }
            @Override public int getEnergyStored() { return stored; }
            @Override public int getMaxEnergyStored() { return capacity; }
            @Override public boolean canExtract() { return canExtract; }
            @Override public boolean canReceive() { return canReceive; }
        };
    }

    private static IEnergyStorage unreadable() {
        return new IEnergyStorage() {
            @Override public int receiveEnergy(int maxReceive, boolean simulate) { return 0; }
            @Override public int extractEnergy(int maxExtract, boolean simulate) { return 0; }
            @Override public int getEnergyStored() { throw new IllegalStateException("fixture"); }
            @Override public int getMaxEnergyStored() { return 1_200; }
            @Override public boolean canExtract() { return true; }
            @Override public boolean canReceive() { return true; }
        };
    }
}
