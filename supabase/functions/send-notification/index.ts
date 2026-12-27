// Supabase Edge Function: send-notification
// تُرسل إشعاراً فورياً عبر Firebase Cloud Messaging (FCM HTTP v1)
// عند إضافة سجل جديد في جدول public.notifications (Database Webhook)
//
// المتغيرات المطلوبة في Supabase Secrets:
//   SUPABASE_URL
//   SUPABASE_SERVICE_ROLE_KEY
//   FCM_SERVER_KEY (أو ربط Service Account لـ FCM HTTP v1)

import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

Deno.serve(async (req) => {
  try {
    const payload = await req.json();
    const record = payload.record;
    if (!record?.generator_id || !record?.title) {
      return new Response(JSON.stringify({ ok: false, error: "Invalid payload" }), { status: 400 });
    }

    const supabaseUrl = Deno.env.get("SUPABASE_URL")!;
    const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
    const supabase = createClient(supabaseUrl, serviceRoleKey);

    let tokenQuery = supabase
      .from("device_tokens")
      .select("fcm_token, user_id")
      .eq("generator_id", record.generator_id);

    if (record.target_subscriber_id) {
      const { data: sub } = await supabase
        .from("subscribers")
        .select("user_id")
        .eq("id", record.target_subscriber_id)
        .single();
      if (sub?.user_id) {
        tokenQuery = tokenQuery.eq("user_id", sub.user_id);
      }
    }

    const { data: tokens } = await tokenQuery;
    const fcmTokens = (tokens ?? []).map((t) => t.fcm_token).filter(Boolean);

    // يمكن تفعيل الإرسال الفعلي عبر FCM HTTP v1 هنا بعد إضافة بيانات Firebase Service Account
    return new Response(
      JSON.stringify({
        ok: true,
        notificationId: record.id,
        title: record.title,
        recipientsFound: fcmTokens.length,
      }),
      { headers: { "Content-Type": "application/json" } }
    );
  } catch (err) {
    return new Response(JSON.stringify({ ok: false, error: String(err) }), { status: 500 });
  }
});
