export default function ErrorMessage({ message }) {
  return message ? <div className="err" role="alert">{message}</div> : null;
}
