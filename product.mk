# DOIT-OS product layer.
# LineageOS inherits vendor/extra/product.mk at the top of vendor/lineage/config/common.mk.

ifeq ($(WITH_GMS),true)
$(error DOIT-OS does not ship Google apps: unset WITH_GMS)
endif

PRODUCT_PACKAGE_OVERLAYS += vendor/extra/overlay

PRODUCT_PACKAGES += \
    DoitDebloat
