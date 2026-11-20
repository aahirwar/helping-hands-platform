import xml.etree.ElementTree as ET
from xml.dom import minidom

def build_erd():
    contexts = [
        {
            "id": "ctx_verification",
            "name": "Community & Verification Bounded Context",
            "x": 30, "y": 120, "w": 650, "h": 720,
            "fill": "#fffdf0", "stroke": "#d6b656"
        },
        {
            "id": "ctx_notification",
            "name": "Multichannel Notification Bounded Context",
            "x": 1230, "y": 120, "w": 1000, "h": 460,
            "fill": "#faf5fc", "stroke": "#9673a6"
        },
        {
            "id": "ctx_user",
            "name": "Identity, User & Trust Bounded Context",
            "x": 530, "y": 340, "w": 640, "h": 1060,
            "fill": "#f4f8fd", "stroke": "#6c8ebf"
        },
        {
            "id": "ctx_need_fulfillment",
            "name": "Need Lifecycle & Fulfillment Bounded Context",
            "x": 1230, "y": 640, "w": 1020, "h": 820,
            "fill": "#f3faf3", "stroke": "#82b366"
        },
        {
            "id": "ctx_impact",
            "name": "Impact, Metrics & Transparency Bounded Context",
            "x": 1590, "y": 950, "w": 660, "h": 500,
            "fill": "#f0f9ff", "stroke": "#0288d1"
        }
    ]

    entities = [
        # IDENTITY & USER SERVICE
        {
            "id": "users",
            "name": "users",
            "x": 880, "y": 680, "w": 260,
            "fill": "#dae8fc", "stroke": "#6c8ebf",
            "cols": [
                ("+ id: UUID", "PK"),
                ("* role: VARCHAR(32)", "NOT NULL"),
                ("* display_name: VARCHAR(160)", "NOT NULL"),
                ("* phone: VARCHAR(32)", "UNIQUE"),
                ("  email: VARCHAR(255)", "NULL"),
                ("* locality: VARCHAR(160)", "NOT NULL"),
                ("  help_areas: TEXT[]", "DEFAULT '{}'"),
                ("* trust_score: INTEGER", "DEFAULT 0"),
                ("* onboarding_status: VARCHAR(32)", "DEFAULT 'REGISTERED'"),
                ("* kyc_status: VARCHAR(32)", "DEFAULT 'NOT_STARTED'"),
                ("* created_at: TIMESTAMP", "DEFAULT NOW()"),
                ("* updated_at: TIMESTAMP", "DEFAULT NOW()")
            ]
        },
        {
            "id": "user_preferences",
            "name": "user_preferences",
            "x": 560, "y": 680, "w": 250,
            "fill": "#dae8fc", "stroke": "#6c8ebf",
            "cols": [
                ("+ user_id: UUID", "PK, FK -> users"),
                ("* preferred_language: VARCHAR(16)", "DEFAULT 'en'"),
                ("  notification_channels: TEXT[]", "DEFAULT '{}'"),
                ("* consent_share_profile: BOOLEAN", "DEFAULT FALSE"),
                ("* consent_contact: BOOLEAN", "DEFAULT FALSE"),
                ("* consent_data_processing: BOOLEAN", "DEFAULT TRUE"),
                ("* updated_at: TIMESTAMP", "DEFAULT NOW()")
            ]
        },
        {
            "id": "user_addresses",
            "name": "user_addresses",
            "x": 560, "y": 920, "w": 250,
            "fill": "#dae8fc", "stroke": "#6c8ebf",
            "cols": [
                ("+ user_id: UUID", "PK, FK -> users"),
                ("* line1: VARCHAR(255)", "NOT NULL"),
                ("  line2: VARCHAR(255)", "NULL"),
                ("* city: VARCHAR(120)", "NOT NULL"),
                ("* state: VARCHAR(120)", "NOT NULL"),
                ("* postal_code: VARCHAR(20)", "NOT NULL"),
                ("* country: VARCHAR(80)", "DEFAULT 'IN'"),
                ("  latitude: DOUBLE PRECISION", "NULL"),
                ("  longitude: DOUBLE PRECISION", "NULL"),
                ("  service_radius_km: INTEGER", "1 - 500"),
                ("* updated_at: TIMESTAMP", "DEFAULT NOW()")
            ]
        },
        {
            "id": "kyc_documents",
            "name": "kyc_documents",
            "x": 880, "y": 380, "w": 260,
            "fill": "#dae8fc", "stroke": "#6c8ebf",
            "cols": [
                ("+ id: UUID", "PK"),
                ("* user_id: UUID", "FK -> users"),
                ("* document_type: VARCHAR(64)", "NOT NULL"),
                ("* document_uri: TEXT", "NOT NULL"),
                ("* status: VARCHAR(32)", "NOT NULL"),
                ("  reviewer_id: UUID", "FK -> users"),
                ("  notes: TEXT", "NULL"),
                ("* submitted_at: TIMESTAMP", "DEFAULT NOW()"),
                ("  reviewed_at: TIMESTAMP", "NULL")
            ]
        },
        {
            "id": "trust_signals",
            "name": "trust_signals",
            "x": 560, "y": 1250, "w": 250,
            "fill": "#dae8fc", "stroke": "#6c8ebf",
            "cols": [
                ("+ id: UUID", "PK"),
                ("* user_id: UUID", "FK -> users"),
                ("* signal_type: VARCHAR(64)", "NOT NULL"),
                ("* score_delta: INTEGER", "-100..+100"),
                ("* source: VARCHAR(120)", "NOT NULL"),
                ("  notes: TEXT", "NULL"),
                ("* created_at: TIMESTAMP", "DEFAULT NOW()")
            ]
        },
        {
            "id": "user_sessions",
            "name": "user_sessions",
            "x": 880, "y": 1050, "w": 260,
            "fill": "#dae8fc", "stroke": "#6c8ebf",
            "cols": [
                ("+ id: UUID", "PK"),
                ("* user_id: UUID", "FK -> users"),
                ("* channel: VARCHAR(32)", "NOT NULL"),
                ("* subject: VARCHAR(255)", "NOT NULL"),
                ("* otp_verified: BOOLEAN", "DEFAULT FALSE"),
                ("* expires_at: TIMESTAMP", "NOT NULL"),
                ("* created_at: TIMESTAMP", "DEFAULT NOW()")
            ]
        },
        {
            "id": "admin_review_actions",
            "name": "admin_review_actions",
            "x": 880, "y": 1280, "w": 260,
            "fill": "#dae8fc", "stroke": "#6c8ebf",
            "cols": [
                ("+ id: UUID", "PK"),
                ("* target_user_id: UUID", "FK -> users"),
                ("  admin_id: UUID", "FK -> users"),
                ("* action: VARCHAR(64)", "NOT NULL"),
                ("  notes: TEXT", "NULL"),
                ("* created_at: TIMESTAMP", "DEFAULT NOW()")
            ]
        },

        # NEED MANAGEMENT & FULFILLMENT
        {
            "id": "need_requests",
            "name": "need_requests",
            "x": 1260, "y": 680, "w": 270,
            "fill": "#d5e8d4", "stroke": "#82b366",
            "cols": [
                ("+ id: UUID", "PK"),
                ("* beneficiary_id: UUID", "FK -> users"),
                ("* category: VARCHAR(64)", "NOT NULL"),
                ("* description: TEXT", "NOT NULL"),
                ("* urgency: VARCHAR(32)", "NOT NULL"),
                ("* locality: VARCHAR(160)", "NOT NULL"),
                ("* status: VARCHAR(32)", "NOT NULL"),
                ("  documents: TEXT[]", "DEFAULT '{}'"),
                ("* priority_score: INTEGER", "DEFAULT 0"),
                ("  assigned_team: VARCHAR(120)", "NULL"),
                ("  latitude: DOUBLE PRECISION", "NULL"),
                ("  longitude: DOUBLE PRECISION", "NULL"),
                ("  available_from: TIMESTAMP", "NULL"),
                ("  sla_due_at: TIMESTAMP", "NULL"),
                ("* created_at: TIMESTAMP", "DEFAULT NOW()"),
                ("* updated_at: TIMESTAMP", "DEFAULT NOW()")
            ]
        },
        {
            "id": "commitments",
            "name": "commitments",
            "x": 1620, "y": 680, "w": 260,
            "fill": "#d5e8d4", "stroke": "#82b366",
            "cols": [
                ("+ id: UUID", "PK"),
                ("* need_id: UUID", "FK -> need_requests"),
                ("* helper_id: UUID", "FK -> users"),
                ("* commitment_type: VARCHAR(64)", "NOT NULL"),
                ("* status: VARCHAR(32)", "NOT NULL"),
                ("* created_at: TIMESTAMP", "DEFAULT NOW()")
            ]
        },
        {
            "id": "fulfillment_records",
            "name": "fulfillment_records",
            "x": 1960, "y": 680, "w": 260,
            "fill": "#d5e8d4", "stroke": "#82b366",
            "cols": [
                ("+ id: UUID", "PK"),
                ("* commitment_id: UUID", "FK -> commitments"),
                ("  proof_uri: TEXT", "NULL"),
                ("* beneficiary_confirmed: BOOLEAN", "DEFAULT FALSE"),
                ("* status: VARCHAR(32)", "NOT NULL"),
                ("  closed_at: TIMESTAMP", "NULL")
            ]
        },
        {
            "id": "need_audit_logs",
            "name": "need_audit_logs",
            "x": 1260, "y": 1140, "w": 260,
            "fill": "#d5e8d4", "stroke": "#82b366",
            "cols": [
                ("+ id: UUID", "PK"),
                ("* need_id: UUID", "FK -> need_requests"),
                ("  actor_id: UUID", "FK -> users"),
                ("* action: VARCHAR(80)", "NOT NULL"),
                ("  details: TEXT", "NULL"),
                ("* created_at: TIMESTAMP", "DEFAULT NOW()")
            ]
        },
        {
            "id": "need_domain_events",
            "name": "need_domain_events",
            "x": 1260, "y": 1340, "w": 260,
            "fill": "#d5e8d4", "stroke": "#82b366",
            "cols": [
                ("+ id: UUID", "PK"),
                ("* aggregate_id: UUID", "NOT NULL"),
                ("* event_type: VARCHAR(80)", "NOT NULL"),
                ("* payload: TEXT", "NOT NULL"),
                ("* published: BOOLEAN", "DEFAULT FALSE"),
                ("* created_at: TIMESTAMP", "DEFAULT NOW()")
            ]
        },

        # VERIFICATION CONTEXT
        {
            "id": "verification_cases",
            "name": "verification_cases",
            "x": 60, "y": 160, "w": 270,
            "fill": "#fff2cc", "stroke": "#d6b656",
            "cols": [
                ("+ id: UUID", "PK"),
                ("* subject_type: VARCHAR(32)", "NEED / USER"),
                ("* subject_id: UUID", "NOT NULL"),
                ("* verification_type: VARCHAR(32)", "IDENTITY, COMMUNITY, etc."),
                ("* status: VARCHAR(32)", "IN_REVIEW, APPROVED"),
                ("  requested_by: UUID", "FK -> users"),
                ("  reviewer_id: UUID", "FK -> users"),
                ("* priority: VARCHAR(16)", "DEFAULT 'NORMAL'"),
                ("  sla_due_at: TIMESTAMP", "NULL"),
                ("  trust_score: INTEGER", "NULL"),
                ("  notes: TEXT", "NULL"),
                ("* created_at: TIMESTAMP", "DEFAULT NOW()"),
                ("* updated_at: TIMESTAMP", "DEFAULT NOW()")
            ]
        },
        {
            "id": "verification_documents",
            "name": "verification_documents",
            "x": 390, "y": 160, "w": 260,
            "fill": "#fff2cc", "stroke": "#d6b656",
            "cols": [
                ("+ id: UUID", "PK"),
                ("* case_id: UUID", "FK -> verification_cases"),
                ("* document_type: VARCHAR(64)", "NOT NULL"),
                ("* document_uri: TEXT", "NOT NULL"),
                ("* status: VARCHAR(32)", "PENDING, VALID, INVALID"),
                ("  reviewer_id: UUID", "FK -> users"),
                ("  notes: TEXT", "NULL"),
                ("* created_at: TIMESTAMP", "DEFAULT NOW()"),
                ("  reviewed_at: TIMESTAMP", "NULL")
            ]
        },
        {
            "id": "verification_assignments",
            "name": "verification_assignments",
            "x": 60, "y": 520, "w": 270,
            "fill": "#fff2cc", "stroke": "#d6b656",
            "cols": [
                ("+ id: UUID", "PK"),
                ("* case_id: UUID", "FK -> verification_cases"),
                ("* verifier_id: UUID", "FK -> users"),
                ("* assigned_at: TIMESTAMP", "DEFAULT NOW()"),
                ("  completed_at: TIMESTAMP", "NULL")
            ]
        },
        {
            "id": "verification_field_checks",
            "name": "verification_field_checks",
            "x": 390, "y": 440, "w": 260,
            "fill": "#fff2cc", "stroke": "#d6b656",
            "cols": [
                ("+ id: UUID", "PK"),
                ("* case_id: UUID", "FK -> verification_cases"),
                ("  verifier_id: UUID", "FK -> users"),
                ("* outcome: VARCHAR(32)", "PASSED, FAILED"),
                ("  notes: TEXT", "NULL"),
                ("  location: VARCHAR(255)", "NULL"),
                ("* checked_at: TIMESTAMP", "DEFAULT NOW()")
            ]
        },
        {
            "id": "verification_evidence",
            "name": "verification_evidence",
            "x": 60, "y": 660, "w": 270,
            "fill": "#fff2cc", "stroke": "#d6b656",
            "cols": [
                ("+ id: UUID", "PK"),
                ("* case_id: UUID", "FK -> verification_cases"),
                ("* evidence_type: VARCHAR(64)", "NOT NULL"),
                ("* evidence_uri: TEXT", "NOT NULL"),
                ("  submitted_by: UUID", "FK -> users"),
                ("  notes: TEXT", "NULL"),
                ("* created_at: TIMESTAMP", "DEFAULT NOW()")
            ]
        },
        {
            "id": "verification_audit_logs",
            "name": "verification_audit_logs",
            "x": 390, "y": 650, "w": 260,
            "fill": "#fff2cc", "stroke": "#d6b656",
            "cols": [
                ("+ id: UUID", "PK"),
                ("* case_id: UUID", "FK -> verification_cases"),
                ("  actor_id: UUID", "FK -> users"),
                ("* action: VARCHAR(80)", "NOT NULL"),
                ("  details: TEXT", "NULL"),
                ("* created_at: TIMESTAMP", "DEFAULT NOW()")
            ]
        },

        # NOTIFICATION CONTEXT
        {
            "id": "notification_templates",
            "name": "notification_templates",
            "x": 1260, "y": 160, "w": 260,
            "fill": "#e1d5e7", "stroke": "#9673a6",
            "cols": [
                ("+ id: UUID", "PK"),
                ("* template_key: VARCHAR(120)", "NOT NULL"),
                ("* channel: VARCHAR(32)", "SMS, WHATSAPP, PUSH"),
                ("* language: VARCHAR(16)", "DEFAULT 'en'"),
                ("  subject: VARCHAR(255)", "NULL"),
                ("* body: TEXT", "NOT NULL"),
                ("* active: BOOLEAN", "DEFAULT TRUE"),
                ("* created_at: TIMESTAMP", "DEFAULT NOW()"),
                ("* updated_at: TIMESTAMP", "DEFAULT NOW()")
            ]
        },
        {
            "id": "notification_jobs",
            "name": "notification_jobs",
            "x": 1590, "y": 160, "w": 270,
            "fill": "#e1d5e7", "stroke": "#9673a6",
            "cols": [
                ("+ id: UUID", "PK"),
                ("* source_event_id: UUID", "NOT NULL"),
                ("* event_type: VARCHAR(120)", "NOT NULL"),
                ("  aggregate_id: UUID", "NULL"),
                ("  recipient_user_id: UUID", "FK -> users"),
                ("  recipient_phone: VARCHAR(32)", "NULL"),
                ("  recipient_email: VARCHAR(255)", "NULL"),
                ("  recipient_device_token: TEXT", "NULL"),
                ("* channel: VARCHAR(32)", "SMS, PUSH, etc."),
                ("* template_key: VARCHAR(120)", "NOT NULL"),
                ("* message: TEXT", "NOT NULL"),
                ("* status: VARCHAR(32)", "PENDING, SENT, FAILED"),
                ("* scheduled_at: TIMESTAMP", "NOT NULL"),
                ("* attempts: INTEGER", "DEFAULT 0"),
                ("* max_attempts: INTEGER", "DEFAULT 3"),
                ("  failure_reason: TEXT", "NULL"),
                ("* created_at: TIMESTAMP", "DEFAULT NOW()")
            ]
        },
        {
            "id": "notification_delivery_logs",
            "name": "notification_delivery_logs",
            "x": 1940, "y": 160, "w": 260,
            "fill": "#e1d5e7", "stroke": "#9673a6",
            "cols": [
                ("+ id: UUID", "PK"),
                ("* job_id: UUID", "FK -> notification_jobs"),
                ("* channel: VARCHAR(32)", "NOT NULL"),
                ("* provider: VARCHAR(80)", "EXPO, TWILIO, SES"),
                ("* status: VARCHAR(32)", "NOT NULL"),
                ("  provider_message_id: VARCHAR(160)", "NULL"),
                ("  detail: TEXT", "NULL"),
                ("* created_at: TIMESTAMP", "DEFAULT NOW()")
            ]
        },
        {
            "id": "notification_device_tokens",
            "name": "notification_device_tokens",
            "x": 1260, "y": 420, "w": 260,
            "fill": "#e1d5e7", "stroke": "#9673a6",
            "cols": [
                ("+ user_id: UUID", "PK, FK -> users"),
                ("+ token: TEXT", "PK, Expo/FCM Token"),
                ("* platform: VARCHAR(16)", "ANDROID, IOS, WEB"),
                ("* active: BOOLEAN", "DEFAULT TRUE"),
                ("* created_at: TIMESTAMP", "DEFAULT NOW()"),
                ("* updated_at: TIMESTAMP", "DEFAULT NOW()")
            ]
        },

        # IMPACT & ANALYTICS
        {
            "id": "impact_metric_catalog",
            "name": "impact_metric_catalog",
            "x": 1620, "y": 1000, "w": 260,
            "fill": "#e1f5fe", "stroke": "#0288d1",
            "cols": [
                ("+ metric_key: VARCHAR(120)", "PK"),
                ("* display_name: VARCHAR(160)", "NOT NULL"),
                ("* description: TEXT", "NOT NULL"),
                ("* unit: VARCHAR(40)", "count, currency, hours"),
                ("  source_event_types: TEXT[]", "ARRAY[]"),
                ("* active: BOOLEAN", "DEFAULT TRUE"),
                ("* updated_at: TIMESTAMP", "DEFAULT NOW()")
            ]
        },
        {
            "id": "impact_metric_snapshots",
            "name": "impact_metric_snapshots",
            "x": 1960, "y": 1000, "w": 260,
            "fill": "#e1f5fe", "stroke": "#0288d1",
            "cols": [
                ("+ id: UUID", "PK"),
                ("* metric_key: VARCHAR(120)", "FK -> impact_catalog"),
                ("* period: VARCHAR(32)", "DAILY, MONTHLY, TOTAL"),
                ("  locality: VARCHAR(160)", "NULL"),
                ("  category: VARCHAR(80)", "NULL"),
                ("* value: DOUBLE PRECISION", "NOT NULL"),
                ("* computed_at: TIMESTAMP", "DEFAULT NOW()")
            ]
        },
        {
            "id": "impact_goals",
            "name": "impact_goals",
            "x": 1960, "y": 1260, "w": 260,
            "fill": "#e1f5fe", "stroke": "#0288d1",
            "cols": [
                ("+ id: UUID", "PK"),
                ("* metric_key: VARCHAR(120)", "FK -> impact_catalog"),
                ("* target_value: DOUBLE PRECISION", "NOT NULL"),
                ("* period: VARCHAR(32)", "NOT NULL"),
                ("  locality: VARCHAR(160)", "NULL"),
                ("  due_at: TIMESTAMP", "NULL"),
                ("* active: BOOLEAN", "DEFAULT TRUE"),
                ("* created_at: TIMESTAMP", "DEFAULT NOW()")
            ]
        },
        {
            "id": "impact_outcomes",
            "name": "impact_outcomes",
            "x": 1620, "y": 1260, "w": 260,
            "fill": "#e1f5fe", "stroke": "#0288d1",
            "cols": [
                ("+ id: UUID", "PK"),
                ("* aggregate_id: UUID", "NOT NULL"),
                ("* outcome_type: VARCHAR(120)", "NOT NULL"),
                ("* status: VARCHAR(32)", "NOT NULL"),
                ("  beneficiary_id: UUID", "FK -> users"),
                ("  locality: VARCHAR(160)", "NULL"),
                ("  category: VARCHAR(80)", "NULL"),
                ("* value: DOUBLE PRECISION", "DEFAULT 1"),
                ("  evidence_uri: TEXT", "NULL"),
                ("* recorded_at: TIMESTAMP", "DEFAULT NOW()")
            ]
        }
    ]

    relationships = [
        # User relationships
        ("users", "user_preferences", "1 : 0..1", "user_id", "#6c8ebf"),
        ("users", "user_addresses", "1 : 0..1", "user_id", "#6c8ebf"),
        ("users", "kyc_documents", "1 : N", "user_id", "#6c8ebf"),
        ("users", "trust_signals", "1 : N", "user_id", "#6c8ebf"),
        ("users", "user_sessions", "1 : N", "user_id", "#6c8ebf"),
        ("users", "admin_review_actions", "1 : N", "target_user_id", "#6c8ebf"),
        
        # Core Platform Flows
        ("users", "need_requests", "1 : N", "beneficiary_id", "#2e7d32"),
        ("need_requests", "commitments", "1 : N", "need_id", "#2e7d32"),
        ("users", "commitments", "1 : N", "helper_id", "#2e7d32"),
        ("commitments", "fulfillment_records", "1 : 0..1", "commitment_id", "#2e7d32"),
        ("need_requests", "need_audit_logs", "1 : N", "need_id", "#2e7d32"),
        ("need_requests", "need_domain_events", "1 : N", "aggregate_id", "#2e7d32"),

        # Verification Relationships
        ("verification_cases", "verification_documents", "1 : N", "case_id", "#f57f17"),
        ("verification_cases", "verification_assignments", "1 : N", "case_id", "#f57f17"),
        ("verification_cases", "verification_field_checks", "1 : N", "case_id", "#f57f17"),
        ("verification_cases", "verification_evidence", "1 : N", "case_id", "#f57f17"),
        ("verification_cases", "verification_audit_logs", "1 : N", "case_id", "#f57f17"),
        ("need_requests", "verification_cases", "1 : N", "subject_id", "#d6b656"),

        # Notification Relationships
        ("notification_jobs", "notification_delivery_logs", "1 : N", "job_id", "#7b1fa2"),
        ("users", "notification_device_tokens", "1 : N", "user_id", "#7b1fa2"),

        # Impact Relationships
        ("impact_metric_catalog", "impact_metric_snapshots", "1 : N", "metric_key", "#0288d1"),
        ("impact_metric_catalog", "impact_goals", "1 : N", "metric_key", "#0288d1"),
    ]

    mxfile = ET.Element("mxfile", {
        "host": "app.diagrams.net",
        "modified": "2026-10-06T05:30:00.000Z",
        "agent": "Antigravity",
        "version": "21.0.0",
        "type": "device"
    })

    diagram = ET.SubElement(mxfile, "diagram", {
        "id": "HelpingHandsERD",
        "name": "Helping Hands Platform ER Model"
    })

    model = ET.SubElement(diagram, "mxGraphModel", {
        "dx": "2200", "dy": "1400", "grid": "1", "gridSize": "10",
        "guides": "1", "tooltips": "1", "connect": "1", "arrows": "1",
        "fold": "1", "page": "1", "pageScale": "1", "pageWidth": "2400",
        "pageHeight": "1800", "math": "0", "shadow": "0"
    })

    root = ET.SubElement(model, "root")
    ET.SubElement(root, "mxCell", {"id": "0"})
    ET.SubElement(root, "mxCell", {"id": "1", "parent": "0"})

    # Title Banner
    title_cell = ET.SubElement(root, "mxCell", {
        "id": "title_banner",
        "value": "Helping Hands Platform — Entity Relationship Diagram (Microservices Data Architecture)",
        "style": "rounded=1;whiteSpace=wrap;html=1;fillColor=#1e293b;strokeColor=#0f172a;fontColor=#ffffff;fontSize=18;fontStyle=1;align=center;",
        "vertex": "1",
        "parent": "1"
    })
    ET.SubElement(title_cell, "mxGeometry", {
        "x": "30", "y": "30", "width": "2220", "height": "60", "as": "geometry"
    })

    # Render Context Framing Boxes
    for ctx in contexts:
        ctx_style = (
            f"swimlane;fontStyle=1;align=left;spacingLeft=10;verticalAlign=top;"
            f"startSize=28;collapsible=0;whiteSpace=wrap;html=1;"
            f"fillColor={ctx['fill']};strokeColor={ctx['stroke']};strokeWidth=2;dashed=1;"
            f"fontColor={ctx['stroke']};fontSize=13;"
        )
        ctx_cell = ET.SubElement(root, "mxCell", {
            "id": ctx["id"],
            "value": ctx["name"],
            "style": ctx_style,
            "vertex": "1",
            "parent": "1"
        })
        ET.SubElement(ctx_cell, "mxGeometry", {
            "x": str(ctx["x"]), "y": str(ctx["y"]),
            "width": str(ctx["w"]), "height": str(ctx["h"]),
            "as": "geometry"
        })

    # Render Entities
    for ent in entities:
        col_count = len(ent["cols"])
        header_h = 28
        row_h = 24
        total_h = header_h + (col_count * row_h)

        ent_style = (
            f"swimlane;fontStyle=1;align=center;verticalAlign=top;childLayout=stackLayout;"
            f"horizontal=1;startSize={header_h};horizontalStack=0;resizeParent=1;resizeParentMax=0;"
            f"resizeLast=0;collapsible=1;marginBottom=0;whiteSpace=wrap;html=1;"
            f"fillColor={ent['fill']};strokeColor={ent['stroke']};strokeWidth=1.5;fontSize=13;"
        )

        table_cell = ET.SubElement(root, "mxCell", {
            "id": ent["id"],
            "value": ent["name"],
            "style": ent_style,
            "vertex": "1",
            "parent": "1"
        })
        ET.SubElement(table_cell, "mxGeometry", {
            "x": str(ent["x"]), "y": str(ent["y"]),
            "width": str(ent["w"]), "height": str(total_h),
            "as": "geometry"
        })

        for idx, (col_name, col_meta) in enumerate(ent["cols"]):
            col_id = f"{ent['id']}_c_{idx}"
            col_y = header_h + (idx * row_h)
            is_pk = "PK" in col_meta
            is_fk = "FK" in col_meta

            font_color = "#b71c1c" if is_pk else ("#0d47a1" if is_fk else "#212121")
            label_text = f"{col_name} [{col_meta}]"

            col_style = (
                f"text;strokeColor=none;fillColor=none;align=left;verticalAlign=middle;"
                f"spacingLeft=6;spacingRight=6;overflow=hidden;points=[[0,0.5],[1,0.5]];"
                f"portConstraint=eastwest;rotatable=0;whiteSpace=wrap;html=1;fontSize=11;"
                f"fontColor={font_color};fontStyle={'1' if is_pk else '0'};"
            )

            col_cell = ET.SubElement(root, "mxCell", {
                "id": col_id,
                "value": label_text,
                "style": col_style,
                "vertex": "1",
                "parent": ent["id"]
            })
            ET.SubElement(col_cell, "mxGeometry", {
                "y": str(col_y), "width": str(ent["w"]), "height": str(row_h),
                "as": "geometry"
            })

    # Render Edges
    for idx, (src, dst, card, label, color) in enumerate(relationships):
        edge_id = f"edge_{src}_{dst}_{idx}"
        edge_style = (
            f"edgeStyle=orthogonalEdgeStyle;rounded=1;orthogonalLoop=1;jettySize=auto;html=1;"
            f"startArrow=ERone;startFill=0;endArrow=ERmany;endFill=0;strokeColor={color};strokeWidth=2;"
            f"fontSize=11;fontColor={color};fontStyle=1;"
        )
        edge_val = f"{card} ({label})"
        edge_cell = ET.SubElement(root, "mxCell", {
            "id": edge_id,
            "value": edge_val,
            "style": edge_style,
            "edge": "1",
            "parent": "1",
            "source": src,
            "target": dst
        })
        ET.SubElement(edge_cell, "mxGeometry", {"relative": "1", "as": "geometry"})

    xml_bytes = ET.tostring(mxfile, encoding="utf-8", xml_declaration=True)
    
    docs_path = "/Users/aahirwar/Documents/Projects/helping-hands-platform/docs/er-diagram.drawio"
    with open(docs_path, "wb") as f:
        f.write(xml_bytes)
    print(f"Written: {docs_path} ({len(xml_bytes)} bytes)")

    artifact_path = "/Users/aahirwar/.gemini/antigravity-acp/brain/0b9b0260-eb1c-449c-90f3-bf5af1817938/er-diagram.drawio"
    with open(artifact_path, "wb") as f:
        f.write(xml_bytes)
    print(f"Written: {artifact_path} ({len(xml_bytes)} bytes)")

if __name__ == "__main__":
    build_erd()
