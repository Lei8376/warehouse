<template>
  <div class="cfg">
    <header class="cfg-bar">
      <h2>{{title}}</h2>
      <div class="cfg-actions"><button :disabled="loading" @click="$emit('refresh')">刷新</button><slot name="actions"/></div>
    </header>
    <div v-if="$slots.search" class="cfg-bar cfg-card"><slot name="search"/></div>
    <div v-if="tabs?.length" class="cfg-bar cfg-card">
      <div class="cfg-tabs"><button v-for="t in tabs" :key="t" :aria-pressed="tab===t" @click="tab=t">{{t}}</button></div>
      <slot name="tools"/>
    </div>
    <slot/>
  </div>
</template>
<script setup lang="ts">
defineProps<{title:string;tabs?:string[];loading?:boolean}>()
defineEmits(['refresh'])
const tab=defineModel<string>('tab')
</script>
<style>
.cfg{--line:#dbe4ee;--blue:#005bbf;--el-color-primary:var(--blue);--pager-height:44px;display:flex;flex-direction:column;gap:12px;height:100dvh;padding:12px 16px;color:#172131;font-size:14px;background:#f6f9fc;min-width:0}
.cfg-bar,.cfg-actions,.cfg-filter{display:flex;align-items:center;flex-wrap:wrap;gap:8px}
.cfg-bar{min-height:36px}
.cfg-actions{margin-left:auto}
.cfg h2{font-size:18px;font-weight:700;margin-right:12px}
.cfg-scope{font-size:13px;color:#586980;border-left:1px solid #cbd6e4;padding-left:16px}
.cfg-card,.cfg-panel,.cfg-list{background:white;border:1px solid var(--line);border-radius:11px;min-width:0}
.cfg-card{padding:10px 12px}
.cfg-panel{padding:20px;overflow:auto}
.cfg-bar button:not(.el-button),.cfg-action{height:32px;padding:0 12px;border-radius:7px;border:1px solid #bbc9da;background:white;white-space:nowrap;font-size:13px;font-weight:500}
.cfg-bar button:hover:not(:disabled),.cfg-action:hover{border-color:var(--blue);color:var(--blue)}
.cfg-bar button.primary,.cfg-bar button[aria-pressed=true],.cfg-bar button.primary:hover,.cfg-bar button[aria-pressed=true]:hover{background:var(--blue);color:white;border-color:var(--blue)}
.cfg button:disabled{opacity:.45;cursor:not-allowed}
.cfg-tabs{display:flex;max-width:100%;overflow:auto}
.cfg-bar .cfg-tabs button{border-radius:0;margin-right:-1px}
.cfg-bar .cfg-tabs button:first-child{border-radius:7px 0 0 7px}
.cfg-bar .cfg-tabs button:last-child{border-radius:0 7px 7px 0;margin:0}
.cfg-bar .cfg-tabs button[aria-pressed=true]{position:relative}
.cfg-input,.cfg-form :is(input:not([type=checkbox],[type=radio],.el-input__inner,.el-select__input),select,textarea){
  height:34px;font:inherit;font-size:13px;background:white;border:1px solid #bccadd;border-radius:7px;padding:4px 10px;max-width:100%;min-width:0;color:#172131}
select.cfg-input,.cfg-form select{appearance:auto}
.cfg-form{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:16px;align-content:start}
.cfg-form>label{display:grid;gap:6px;align-content:start;font-size:13px;color:#43546b}
.cfg-form input:not([type=checkbox],[type=radio]),.cfg-form select{width:100%}
.cfg-form .wide{grid-column:1/-1}
.cfg h3,.cfg-form h3{font-size:15px;font-weight:650;color:#172131}
.cfg-note{font-size:13px;color:#63738a;line-height:1.65}
.cfg-list{flex:1;min-height:0;display:flex;flex-direction:column;overflow:hidden}
.cfg-scroll{flex:1;overflow:auto;min-height:0}
.cfg-table{width:100%;text-align:left;white-space:nowrap;table-layout:fixed}
.cfg-table td,.cfg-table th{padding:0 14px;overflow:hidden;text-overflow:ellipsis;height:49px;border-bottom:1px solid #e6edf4}
.cfg-table th{position:sticky;top:0;background:#ecf2f7;font-weight:600;height:40px;font-size:13px;z-index:1}
.cfg-table tbody tr:hover{background:#f6faff}
.cfg-table button,.cfg-link{color:var(--blue);font-size:14px}
.cfg-table button+button{margin-left:16px}
.cfg-table .danger{color:#bf313d}
.cfg-tag{display:inline-flex;align-items:center;gap:6px;background:#f0f3f7;color:#64748b;font-size:12px;padding:3px 8px;border-radius:5px}
.cfg-tag.on{background:#e7f7ef;color:#11754f}
.cfg-tag.warn{background:#fff3dc;color:#935307}
.cfg-row{display:flex;gap:14px;align-items:center;justify-content:space-between;padding:18px 0;border-bottom:1px solid #e6edf4}
.cfg-row:last-child{border:0}
.cfg-row p{margin-top:4px}
.cfg-drawer .el-drawer__header{margin:0;padding:18px 22px;border-bottom:1px solid #e3eaf3;color:#142034;font-weight:600}
.cfg-drawer .el-drawer__footer{border-top:1px solid #e3eaf3;padding:14px 22px}
.cfg-drawer .el-tabs__header{margin-bottom:20px}
.cfg-split{display:flex;min-height:0;flex:1;gap:12px}
.cfg-rail{display:flex;flex-direction:column;gap:5px;min-width:150px;padding:8px}
.cfg-rail button{text-align:left;padding:10px 14px;border-radius:7px}
.cfg-rail button:hover{background:#f3f7fc}
.cfg-rail button[aria-pressed=true]{background:#e8f2ff;color:#005bbf;font-weight:600}
@media(max-width:1040px){.cfg{--pager-height:78px}}
@media(max-width:767px),(max-height:599px){.cfg{height:auto;min-height:100dvh;padding:12px 12px 108px}.cfg-scroll{min-height:340px}.cfg-split{flex-direction:column}.cfg-rail{flex-direction:row;overflow:auto;white-space:nowrap}.cfg-form{grid-template-columns:1fr}.cfg .cfg-panel{padding:12px}}
</style>
