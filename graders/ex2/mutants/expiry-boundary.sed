# expired on the expiry day instead of the day after
s/now\.isAfter(ad\.getExpiresAt())/!now.isBefore(ad.getExpiresAt())/
