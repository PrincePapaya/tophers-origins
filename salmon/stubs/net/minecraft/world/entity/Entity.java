package net.minecraft.world.entity;
/** Only the members Salmon uses, under their SRG (runtime) names. */
public abstract class Entity implements net.minecraftforge.common.extensions.IForgeEntity {
  /** tickCount */ public int f_19797_;
  /** wasTouchingWater (made public by accesstransformer.cfg) */ public boolean f_19798_;
  /** wasEyeInWater (made public by accesstransformer.cfg) */ public boolean f_19800_;
  /** fallDistance */ public float f_19789_;
  /** invulnerableTime */ public int f_19802_;
  /** setSprinting */ public void m_6858_(boolean b) {}
  /** isShiftKeyDown */ public boolean m_6144_() { return false; }
  /** getTags */ public java.util.Set<String> m_19880_() { return null; }
  /** setAirSupply */ public void m_20301_(int air) {}
  /** getAirSupply */ public int m_20146_() { return 0; }
  /** isSwimming */ public boolean m_6069_() { return false; }
  /** setSwimming */ public void m_20282_(boolean b) {}
  /** isSprinting */ public boolean m_20142_() { return false; }
  /** isPassenger */ public boolean m_20159_() { return false; }
  /** onGround */ public boolean m_20096_() { return false; }
  /** level */ public net.minecraft.world.level.Level m_9236_() { return null; }
  /** getX */ public double m_20185_() { return 0; }
  /** getY */ public double m_20186_() { return 0; }
  /** getZ */ public double m_20189_() { return 0; }
  /** getDeltaMovement */ public net.minecraft.world.phys.Vec3 m_20184_() { return null; }
  /** setDeltaMovement */ public void m_20256_(net.minecraft.world.phys.Vec3 v) {}
  /** getXRot */ public float m_146909_() { return 0; }
}
