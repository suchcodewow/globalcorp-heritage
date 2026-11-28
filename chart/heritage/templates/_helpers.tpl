{{- define "heritage.name" -}}globalcorp-heritage{{- end -}}

{{- define "heritage.labels" -}}
app.kubernetes.io/name: {{ include "heritage.name" . }}
app.kubernetes.io/instance: {{ .Release.Name }}
app.kubernetes.io/version: {{ .Values.image.tag | quote }}
app.kubernetes.io/part-of: globalcorp
app.kubernetes.io/managed-by: {{ .Release.Service }}
{{- end -}}

{{- define "heritage.selectorLabels" -}}
app.kubernetes.io/name: {{ include "heritage.name" . }}
app.kubernetes.io/instance: {{ .Release.Name }}
{{- end -}}
