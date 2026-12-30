# DOIT-OS product layer.
# LineageOS inherits vendor/extra/product.mk at the top of vendor/lineage/config/common.mk.

ifeq ($(WITH_GMS),true)
$(error DOIT-OS does not ship Google apps: unset WITH_GMS)
endif

# Hardening guards. See docs/HARDENING.md.
ifeq ($(TARGET_BUILD_VARIANT),eng)
$(error DOIT-OS does not support eng builds: they turn off ADB authentication)
endif
ifdef WITH_ADB_INSECURE
$(error DOIT-OS keeps ADB authentication on: unset WITH_ADB_INSECURE)
endif
ifeq ($(WITH_SU),true)
$(error DOIT-OS does not ship root: unset WITH_SU)
endif

PRODUCT_PACKAGE_OVERLAYS += vendor/extra/overlay

PRODUCT_PACKAGES += \
    DoitDebloat

# Boot animation. Regenerate with bootanimation/make_bootanimation.py.
TARGET_BOOTANIMATION := vendor/extra/bootanimation/bootanimation.zip
