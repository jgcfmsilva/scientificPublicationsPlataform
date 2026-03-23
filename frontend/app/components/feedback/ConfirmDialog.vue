<template>
  <BaseModal
    v-if="dialog"
    :open="true"
    :title="dialog.title || 'Confirmar acao'"
    :subtitle="dialog.message"
    subtitle-class="text-ink-800"
    @close="cancel"
  >
    <template #actions>
      <BaseButton variant="danger" @click="cancel">
        {{ dialog.cancelText || "Cancelar" }}
      </BaseButton>
      <BaseButton
        :variant="dialog.tone === 'danger' ? 'danger' : 'primary'"
        @click="confirm"
      >
        {{ dialog.confirmText || "Confirmar" }}
      </BaseButton>
    </template>
  </BaseModal>
</template>

<script setup lang="ts">
const { dialog, confirm, cancel } = useConfirm();
</script>
