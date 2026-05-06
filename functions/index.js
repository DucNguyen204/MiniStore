const functions = require("firebase-functions");
const sgMail = require("@sendgrid/mail");

sgMail.setApiKey(functions.config().sendgrid.key);

exports.sendEmail = functions.https.onCall(async (data) => {
  const {to, subject, body} = data;

  if (!to || !subject || !body) {
    throw new functions.https.HttpsError(
        "invalid-argument",
        "Missing fields",
    );
  }

  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(to)) {
    throw new functions.https.HttpsError(
        "invalid-argument",
        "Invalid email format",
    );
  }

  try {
    await sgMail.send({
      to,
      from: "ducnguyen30214@gmail.com",
      subject,
      text: body,
      html: body.replace(/\n/g, "<br>"),
    });

    return {success: true};
  } catch (err) {
    console.error(err);
    throw new functions.https.HttpsError("internal", err.message);
  }
});
