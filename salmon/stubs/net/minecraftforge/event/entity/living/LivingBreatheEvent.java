package net.minecraftforge.event.entity.living;
public class LivingBreatheEvent extends LivingEvent {
  public boolean canBreathe() { return false; }
  public void setCanBreathe(boolean b) {}
  public boolean canRefillAir() { return false; }
  public void setCanRefillAir(boolean b) {}
  public int getConsumeAirAmount() { return 0; }
  public void setConsumeAirAmount(int a) {}
  public void setRefillAirAmount(int a) {}
}
